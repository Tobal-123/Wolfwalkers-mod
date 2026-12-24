package com.example.wolfwalkers.network;

import com.example.wolfwalkers.client.ClientWolfVariants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client: which 1.20.5 variant a vanilla wolf has. */
public class WolfVariantPacket {
    private final int entityId;
    private final String variant;

    public WolfVariantPacket(int entityId, String variant) {
        this.entityId = entityId;
        this.variant = variant;
    }

    public static void encode(WolfVariantPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeUtf(msg.variant);
    }

    public static WolfVariantPacket decode(FriendlyByteBuf buf) {
        return new WolfVariantPacket(buf.readVarInt(), buf.readUtf());
    }

    public static void handle(WolfVariantPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientWolfVariants.set(msg.entityId, msg.variant));
        ctx.get().setPacketHandled(true);
    }
}
