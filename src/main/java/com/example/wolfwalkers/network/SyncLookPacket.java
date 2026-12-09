package com.example.wolfwalkers.network;

import com.example.wolfwalkers.client.ClientLook;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client: the look the server has stored for you (sent on login and after changes). */
public class SyncLookPacket {
    private final int coat;
    private final int eyes;

    public SyncLookPacket(int coat, int eyes) {
        this.coat = coat;
        this.eyes = eyes;
    }

    public static void encode(SyncLookPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.coat);
        buf.writeVarInt(msg.eyes);
    }

    public static SyncLookPacket decode(FriendlyByteBuf buf) {
        return new SyncLookPacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(SyncLookPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientLook.set(msg.coat, msg.eyes));
        ctx.get().setPacketHandled(true);
    }
}
