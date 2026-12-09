package com.figurapanicexempt.mixin;

import com.figurapanicexempt.client.PanicExemption;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.figuramc.figura.gui.FiguraGui;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Figura draws the HUD parts of the camera entity's avatar here and skips it during panic. When the camera
 * entity is exempt (the local player, or a player being spectated), draw it as usual: Figura already hides
 * the vanilla HUD for that avatar if its script asks, so skipping this would leave no HUD at all.
 */
@Mixin(value = FiguraGui.class, remap = false)
public abstract class FiguraGuiMixin {

    @ModifyExpressionValue(method = "onRender",
            at = @At(value = "FIELD", target = "Lorg/figuramc/figura/avatar/AvatarManager;panic:Z", opcode = Opcodes.GETSTATIC))
    private static boolean figurapanicexempt$drawExemptHud(boolean panic) {
        if (!panic)
            return false;
        Entity camera = Minecraft.getInstance().getCameraEntity();
        return PanicExemption.hides(true, camera instanceof Player ? camera.getUUID() : null);
    }
}
