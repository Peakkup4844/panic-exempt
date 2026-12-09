package com.figurapanicexempt.server;

import com.figurapanicexempt.FiguraPanicExempt;
import com.figurapanicexempt.network.ExemptNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FiguraPanicExempt.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ServerEvents {
    private ServerEvents() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        ExemptCommand.register(event.getDispatcher());
    }

    // Send the current list to each player as they join.
    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player)
            ExemptNetwork.sendTo(player, ExemptSavedData.get(player.server).ids());
    }
}
