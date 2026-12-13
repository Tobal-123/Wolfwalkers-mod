package com.example.wolfwalkers.network;

import com.example.wolfwalkers.client.VillagerTalkScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client: what the villager answers, shown in the conversation screen. */
public class VillagerReplyPacket {
    public final int entityId;
    public final Component line;

    public VillagerReplyPacket(int entityId, Component line) {
        this.entityId = entityId;
        this.line = line;
    }

    public static void encode(VillagerReplyPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeComponent(msg.line);
    }

    public static VillagerReplyPacket decode(FriendlyByteBuf buf) {
        return new VillagerReplyPacket(buf.readVarInt(), buf.readComponent());
    }

    public static void handle(VillagerReplyPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> VillagerTalkScreen.reply(msg)));
        ctx.get().setPacketHandled(true);
    }
}
