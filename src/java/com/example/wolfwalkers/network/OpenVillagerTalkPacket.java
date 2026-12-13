package com.example.wolfwalkers.network;

import com.example.wolfwalkers.client.VillagerTalkScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server -> client: opens the conversation screen with a villager. Carries what the village thinks of wolfwalkers
 * (the bar at the bottom of the screen): how many villagers were counted and the share that is not against them.
 */
public class OpenVillagerTalkPacket {
    public final int entityId;
    public final int voters;
    public final int lovePct;

    public OpenVillagerTalkPacket(int entityId, int voters, int lovePct) {
        this.entityId = entityId;
        this.voters = voters;
        this.lovePct = lovePct;
    }

    public static void encode(OpenVillagerTalkPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeVarInt(msg.voters);
        buf.writeByte(msg.lovePct);
    }

    public static OpenVillagerTalkPacket decode(FriendlyByteBuf buf) {
        return new OpenVillagerTalkPacket(buf.readVarInt(), buf.readVarInt(), buf.readByte());
    }

    public static void handle(OpenVillagerTalkPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> VillagerTalkScreen.open(msg)));
        ctx.get().setPacketHandled(true);
    }
}
