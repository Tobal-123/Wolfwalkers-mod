package com.example.wolfwalkers.network;

import com.example.wolfwalkers.village.VillagerTalk;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: the topic the player picked in the conversation screen (see {@link VillagerTalk}). */
public class VillagerTalkPacket {
    public final int entityId;
    public final int topic;

    public VillagerTalkPacket(int entityId, int topic) {
        this.entityId = entityId;
        this.topic = topic;
    }

    public static void encode(VillagerTalkPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeByte(msg.topic);
    }

    public static VillagerTalkPacket decode(FriendlyByteBuf buf) {
        return new VillagerTalkPacket(buf.readVarInt(), buf.readByte());
    }

    public static void handle(VillagerTalkPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) VillagerTalk.handleTopic(player, msg.entityId, msg.topic);
        });
        ctx.get().setPacketHandled(true);
    }
}
