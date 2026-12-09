package com.figurapanicexempt.network;

import com.figurapanicexempt.FiguraPanicExempt;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Set;
import java.util.UUID;

public final class ExemptNetwork {
    // Keep "1" while the mod is optional on both sides: a different version on each side refuses the
    // connection. Add a new message id instead of changing an existing message.
    private static final String PROTOCOL = "1";

    // acceptMissingOr: players without this mod can still join; it simply has no effect for them.
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(FiguraPanicExempt.MOD_ID, "main"),
            () -> PROTOCOL,
            NetworkRegistry.acceptMissingOr(PROTOCOL),
            NetworkRegistry.acceptMissingOr(PROTOCOL));

    private ExemptNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(SyncExemptListPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncExemptListPacket::encode)
                .decoder(SyncExemptListPacket::decode)
                .consumerMainThread(SyncExemptListPacket::handle)
                .add();
    }

    public static void sendTo(ServerPlayer player, Set<UUID> ids) {
        if (hasMod(player))
            player.connection.send(toPacket(ids));
    }

    public static void sendToAll(MinecraftServer server, Set<UUID> ids) {
        Packet<?> packet = null; // encoded once, only if someone needs it
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!hasMod(player))
                continue;
            if (packet == null)
                packet = toPacket(ids);
            player.connection.send(packet);
        }
    }

    private static Packet<?> toPacket(Set<UUID> ids) {
        return CHANNEL.toVanillaPacket(new SyncExemptListPacket(ids), NetworkDirection.PLAY_TO_CLIENT);
    }

    // Clients without this mod are skipped. Fake players (used by some mods) have no network connection.
    private static boolean hasMod(ServerPlayer player) {
        return !(player instanceof FakePlayer) && CHANNEL.isRemotePresent(player.connection.connection);
    }
}
