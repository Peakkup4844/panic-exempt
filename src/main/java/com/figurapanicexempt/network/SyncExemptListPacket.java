package com.figurapanicexempt.network;

import com.figurapanicexempt.client.ExemptList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/** Server to client: the full list of exempt player UUIDs. */
public record SyncExemptListPacket(Set<UUID> ids) {
    /** The most players the list can hold. The server never stores more, and the client rejects a bigger list. */
    public static final int MAX_ENTRIES = 4096;

    public void encode(FriendlyByteBuf buf) {
        buf.writeCollection(ids, FriendlyByteBuf::writeUUID);
    }

    public static SyncExemptListPacket decode(FriendlyByteBuf buf) {
        return new SyncExemptListPacket(buf.readCollection(FriendlyByteBuf.limitValue(HashSet::new, MAX_ENTRIES), FriendlyByteBuf::readUUID));
    }

    public static void handle(SyncExemptListPacket msg, Supplier<NetworkEvent.Context> ctx) {
        // Forge already drops this message if a client sends it, because it is registered PLAY_TO_CLIENT.
        // Checked here too: on a LAN world the host's client shares this list with the server.
        if (ctx.get().getDirection() == NetworkDirection.PLAY_TO_CLIENT)
            ExemptList.replace(msg.ids());
    }
}
