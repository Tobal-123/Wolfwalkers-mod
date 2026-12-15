package com.example.wolfwalkers.network;

import com.example.wolfwalkers.client.VillagerTalkScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server -> client: opens the conversation screen with a villager. Carries what the village thinks of wolfwalkers
 * (the bar at the bottom of the screen): how many villagers were counted and the share that is not against them, and
 * what the village thinks of the player (standing -100..100) and whether the player carries an errand from this villager.
 */
public class OpenVillagerTalkPacket {
    public final int entityId;
    public final int voters;
    public final int lovePct;
    public final int standing;
    public final boolean favorActive;
    /** Job of the villager that sent a message the player carries for this one ("" = none). */
    public final String messageFrom;

    public OpenVillagerTalkPacket(int entityId, int voters, int lovePct, int standing, boolean favorActive, String messageFrom) {
        this.entityId = entityId;
        this.voters = voters;
        this.lovePct = lovePct;
        this.standing = standing;
        this.favorActive = favorActive;
        this.messageFrom = messageFrom;
    }

    public static void encode(OpenVillagerTalkPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeVarInt(msg.voters);
        buf.writeByte(msg.lovePct);
        buf.writeByte(msg.standing);
        buf.writeBoolean(msg.favorActive);
        buf.writeUtf(msg.messageFrom);
    }

    public static OpenVillagerTalkPacket decode(FriendlyByteBuf buf) {
        return new OpenVillagerTalkPacket(buf.readVarInt(), buf.readVarInt(), buf.readByte(), buf.readByte(), buf.readBoolean(), buf.readUtf());
    }

    public static void handle(OpenVillagerTalkPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> VillagerTalkScreen.open(msg)));
        ctx.get().setPacketHandled(true);
    }
}
