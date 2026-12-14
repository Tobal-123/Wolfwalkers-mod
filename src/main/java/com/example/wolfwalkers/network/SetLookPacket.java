package com.example.wolfwalkers.network;

import com.example.wolfwalkers.util.WolfLook;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: "this is the look I picked". */
public class SetLookPacket {
    private final int coat;
    private final int eyes;

    public SetLookPacket(int coat, int eyes) {
        this.coat = coat;
        this.eyes = eyes;
    }

    public static void encode(SetLookPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.coat);
        buf.writeVarInt(msg.eyes);
    }

    public static SetLookPacket decode(FriendlyByteBuf buf) {
        return new SetLookPacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(SetLookPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                WolfLook.set(player, msg.coat, msg.eyes);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
