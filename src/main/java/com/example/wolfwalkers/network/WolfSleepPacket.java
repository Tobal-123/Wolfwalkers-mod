package com.example.wolfwalkers.network;

import com.example.wolfwalkers.client.ClientWolfSleep;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client: a wolf fell asleep or woke up. */
public class WolfSleepPacket {
    private final int entityId;
    private final boolean asleep;

    public WolfSleepPacket(int entityId, boolean asleep) {
        this.entityId = entityId;
        this.asleep = asleep;
    }

    public static void encode(WolfSleepPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeBoolean(msg.asleep);
    }

    public static WolfSleepPacket decode(FriendlyByteBuf buf) {
        return new WolfSleepPacket(buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(WolfSleepPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientWolfSleep.set(msg.entityId, msg.asleep));
        ctx.get().setPacketHandled(true);
    }
}
