package com.figurapanicexempt.mixin;

import com.figurapanicexempt.client.ExemptList;
import com.figurapanicexempt.client.PanicExemption;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.figuramc.figura.FiguraMod;
import org.figuramc.figura.avatar.Avatar;
import org.figuramc.figura.avatar.AvatarManager;
import org.figuramc.figura.avatar.UserData;
import org.figuramc.figura.ducks.ParticleEngineAccessor;
import org.figuramc.figura.ducks.SoundEngineAccessor;
import org.figuramc.figura.lua.api.particle.ParticleAPI;
import org.figuramc.figura.lua.api.sound.SoundAPI;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Figura 0.1.6 turns avatars off during Panic Mode mainly here, in AvatarManager: the avatar getters return
 * null, and tick and the script events (render, animations, sounds) return early. These injections let the
 * avatars of players on the exempt list keep working while Panic Mode is on; everyone else's avatar stays
 * off exactly as Figura does it. The panic checks inside Figura's renderer mixins are handled by
 * EntityRendererMixin, PlayerTabOverlayMixin and FiguraGuiMixin.
 */
@Mixin(value = AvatarManager.class, remap = false)
public abstract class AvatarManagerMixin {
    @Unique private static final String PANIC = "Lorg/figuramc/figura/avatar/AvatarManager;panic:Z";

    @Shadow @Final private static Map<UUID, UserData> LOADED_USERS;
    @Shadow @Final private static Map<Entity, Avatar> LOADED_CEM;

    // The exempt list as tick last saw it, to notice players taken off it during panic.
    @Unique private static Set<UUID> figurapanicexempt$lastExempt = Set.of();

    // -- getters: Figura's own "if (panic || ...) return null" reads false for exempt players -- //

    @ModifyExpressionValue(method = {"getAvatarForPlayer", "getLoadedAvatar"},
            at = @At(value = "FIELD", target = PANIC, opcode = Opcodes.GETSTATIC), require = 2)
    private static boolean figurapanicexempt$panicForOwner(boolean panic, UUID owner) {
        return PanicExemption.hides(panic, owner);
    }

    @ModifyExpressionValue(method = "getAvatar", at = @At(value = "FIELD", target = PANIC, opcode = Opcodes.GETSTATIC))
    private static boolean figurapanicexempt$panicForEntity(boolean panic, Entity entity) {
        return PanicExemption.hides(panic, entity instanceof Player ? entity.getUUID() : null);
    }

    // -- tick and script events: during panic, run them for exempt avatars only -- //

    @Inject(method = "tickLoadedAvatars", at = @At("HEAD"), cancellable = true)
    private static void figurapanicexempt$tickExempt(CallbackInfo ci) {
        PanicExemption.sync();
        figurapanicexempt$silenceRemoved();
        if (PanicExemption.isOn()) {
            figurapanicexempt$forEachExempt(Avatar::tick);
            ci.cancel();
        }
    }

    @Inject(method = "executeAll", at = @At("HEAD"), cancellable = true)
    private static void figurapanicexempt$executeAllExempt(String src, Consumer<Avatar> consumer, CallbackInfo ci) {
        if (!PanicExemption.isOn())
            return;
        ci.cancel();
        if (ExemptList.all().isEmpty())
            return;

        FiguraMod.pushProfiler(FiguraMod.MOD_ID);
        FiguraMod.pushProfiler(src);
        figurapanicexempt$forEachExempt(consumer);
        FiguraMod.popProfiler(2);
    }

    // -- panic toggle: Figura stops every avatar sound and particle; keep the exempt players' ones -- //

    @Inject(method = "togglePanic", at = @At("TAIL"))
    private static void figurapanicexempt$afterToggle(CallbackInfo ci) {
        PanicExemption.sync();
    }

    @WrapOperation(method = "togglePanic", at = @At(value = "INVOKE",
            target = "Lorg/figuramc/figura/ducks/SoundEngineAccessor;figura$stopAllSounds()V"))
    private static void figurapanicexempt$keepExemptSounds(SoundEngineAccessor engine, Operation<Void> original) {
        Set<UUID> exempt = ExemptList.all();
        boolean exemptPlaying = false;
        for (UUID id : exempt)
            exemptPlaying |= engine.figura$isPlaying(id);

        // Nothing of an exempt player is playing: do exactly what Figura does.
        if (!exemptPlaying) {
            original.call(engine);
            return;
        }
        for (UUID owner : figurapanicexempt$otherOwners(exempt))
            engine.figura$stopSound(owner, null);
    }

    @WrapOperation(method = "togglePanic", at = @At(value = "INVOKE",
            target = "Lorg/figuramc/figura/ducks/ParticleEngineAccessor;figura$clearParticles(Ljava/util/UUID;)V"))
    private static void figurapanicexempt$keepExemptParticles(ParticleEngineAccessor engine, UUID owner, Operation<Void> original) {
        Set<UUID> exempt = ExemptList.all();
        if (owner != null || exempt.isEmpty()) {
            original.call(engine, owner);
            return;
        }
        for (UUID other : figurapanicexempt$otherOwners(exempt))
            engine.figura$clearParticles(other);
    }

    // -- helpers -- //

    @Unique
    private static void figurapanicexempt$forEachExempt(Consumer<Avatar> action) {
        Set<UUID> exempt = ExemptList.all();
        if (exempt.isEmpty())
            return;

        for (UUID id : exempt) {
            Avatar avatar = AvatarManager.getLoadedAvatar(id); // exempt, so this passes Figura's panic check
            if (avatar != null)
                figurapanicexempt$run(avatar, action);
        }
        // Figura also runs the custom entity model (CEM) avatars it can give to player entities
        for (Map.Entry<Entity, Avatar> entry : LOADED_CEM.entrySet()) {
            if (entry.getKey() instanceof Player player && exempt.contains(player.getUUID()) && entry.getValue() != null)
                figurapanicexempt$run(entry.getValue(), action);
        }
    }

    @Unique
    private static void figurapanicexempt$run(Avatar avatar, Consumer<Avatar> action) {
        FiguraMod.pushProfiler(avatar);
        action.accept(avatar);
        FiguraMod.popProfiler();
    }

    // Owners of every loaded avatar that is not exempt.
    @Unique
    private static Set<UUID> figurapanicexempt$otherOwners(Set<UUID> exempt) {
        Set<UUID> owners = new HashSet<>(LOADED_USERS.keySet());
        for (Avatar avatar : LOADED_CEM.values())
            owners.add(avatar.owner);
        owners.removeAll(exempt);
        return owners;
    }

    // A player taken off the list during panic stops being ticked, so stop the sounds and particles
    // their avatar left running, as Figura's panic toggle would have.
    @Unique
    private static void figurapanicexempt$silenceRemoved() {
        Set<UUID> now = ExemptList.all();
        Set<UUID> before = figurapanicexempt$lastExempt;
        if (now == before)
            return;
        figurapanicexempt$lastExempt = now;
        if (!PanicExemption.isOn())
            return;

        for (UUID id : before) {
            if (!now.contains(id)) {
                SoundAPI.getSoundEngine().figura$stopSound(id, null);
                ParticleAPI.getParticleEngine().figura$clearParticles(id);
            }
        }
    }
}
