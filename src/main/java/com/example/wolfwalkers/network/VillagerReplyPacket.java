package com.example.wolfwalkers.network;

import com.example.wolfwalkers.client.VillagerTalkScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server -> client: what the villager answers, shown in the conversation screen, with the player's standing in this
 * village (-100..100) and whether they carry an errand from this villager (both can change with an answer).
 */
public class VillagerReplyPacket {
    public final int entityId;
    public final Component line;
    public final int standing;
    public final boolean favorActive;
    public final String messageFrom;

    public VillagerReplyPacket(int entityId, Component line, int standing, boolean favorActive, String messageFrom) {
        this.entityId = entityId;
        this.line = line;
        this.standing = standing;
        this.favorActive = favorActive;
        this.messageFrom = messageFrom;
    }

    public static void encode(VillagerReplyPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeComponent(msg.line);
        buf.writeByte(msg.standing);
        buf.writeBoolean(msg.favorActive);
        buf.writeUtf(msg.messageFrom);
    }

    public static VillagerReplyPacket decode(FriendlyByteBuf buf) {
        return new VillagerReplyPacket(buf.readVarInt(), buf.readComponent(), buf.readByte(), buf.readBoolean(), buf.readUtf());
    }

    public static void handle(VillagerReplyPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> VillagerTalkScreen.reply(msg)));
        ctx.get().setPacketHandled(true);
    }
}
