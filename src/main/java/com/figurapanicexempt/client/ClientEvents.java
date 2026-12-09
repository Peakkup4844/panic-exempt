package com.figurapanicexempt.client;

import com.figurapanicexempt.FiguraPanicExempt;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FiguraPanicExempt.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientEvents {
    private ClientEvents() {}

    // The list belongs to one server, so it never carries over to another one. Dropped on leaving, and again on
    // joining, which also covers a proxy moving the player to another server without a disconnect. The server's
    // own list arrives after the login packet, so it is applied after this.
    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        ExemptList.clear();
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ExemptList.clear();
    }
}
