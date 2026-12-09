package com.figurapanicexempt.mixin;

import com.figurapanicexempt.client.PanicExemption;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Figura's tab list name code (custom text, badges) checks AvatarManager.panic itself.
 * Get the tab list name of an exempt player with panic lifted, so it looks the same as with Panic Mode off.
 * require = 0 for the same reason as in EntityRendererMixin.
 */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {

    @WrapOperation(method = "render",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;getNameForDisplay(Lnet/minecraft/client/multiplayer/PlayerInfo;)Lnet/minecraft/network/chat/Component;"),
            require = 0)
    private Component figurapanicexempt$exemptListName(PlayerTabOverlay overlay, PlayerInfo info, Operation<Component> original) {
        if (!PanicExemption.beginLift(info.getProfile().getId()))
            return original.call(overlay, info);
        try {
            return original.call(overlay, info);
        } finally {
            PanicExemption.endLift();
        }
    }
}
