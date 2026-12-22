package com.example.wolfwalkers.network;

import com.example.wolfwalkers.client.ClientSeats;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: un NPC se sienta o se levanta. "instant" = ya estaba sentado cuando se le empezó a ver. */
public class ChessSeatPacket {
    private final int entityId;
    private final boolean seated, instant;

    public ChessSeatPacket(int entityId, boolean seated, boolean instant) {
        this.entityId = entityId;
        this.seated = seated;
        this.instant = instant;
    }

    public static void encode(ChessSeatPacket m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.entityId);
        buf.writeBoolean(m.seated);
        buf.writeBoolean(m.instant);
    }

    public static ChessSeatPacket decode(FriendlyByteBuf buf) {
        return new ChessSeatPacket(buf.readVarInt(), buf.readBoolean(), buf.readBoolean());
    }

    public static void handle(ChessSeatPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientSeats.receive(msg.entityId, msg.seated, msg.instant)));
        ctx.get().setPacketHandled(true);
    }
}
