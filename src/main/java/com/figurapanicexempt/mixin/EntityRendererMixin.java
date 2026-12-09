package com.figurapanicexempt.mixin;

import com.figurapanicexempt.client.PanicExemption;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Figura's name tag code (custom text, badges, position, hiding) checks AvatarManager.panic itself.
 * Run the name tag of an exempt player with panic lifted, so it looks the same as with Panic Mode off.
 * Only the name tag call is wrapped, not the model or scripts. require = 0: if another mod changes this
 * call, exempt players just keep the vanilla name tag during panic instead of the game crashing.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    @WrapOperation(method = "render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;renderNameTag(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/network/chat/Component;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"),
            require = 0)
    private void figurapanicexempt$exemptNameTag(EntityRenderer<?> renderer, Entity entity, Component text, PoseStack poseStack,
                                                 MultiBufferSource buffers, int light, Operation<Void> original) {
        if (!(entity instanceof Player) || !PanicExemption.beginLift(entity.getUUID())) {
            original.call(renderer, entity, text, poseStack, buffers, light);
            return;
        }
        try {
            original.call(renderer, entity, text, poseStack, buffers, light);
        } finally {
            PanicExemption.endLift();
        }
    }
}
