package com.example.wolfwalkers.network;

import com.example.wolfwalkers.client.ReputationHud;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server -> client: what the village the player is standing in thinks of them (-100..100), for the side bar of the
 * screen (see ReputationHud). {@code inVillage} is false when the player is not in any village: the bar fades away.
 */
public class ReputationPacket {
    public final boolean inVillage;
    public final int standing;

    public ReputationPacket(boolean inVillage, int standing) {
        this.inVillage = inVillage;
        this.standing = standing;
    }

    public static void encode(ReputationPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.inVillage);
        buf.writeByte(msg.standing);
    }

    public static ReputationPacket decode(FriendlyByteBuf buf) {
        return new ReputationPacket(buf.readBoolean(), buf.readByte());
    }

    public static void handle(ReputationPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ReputationHud.update(msg.inVillage, msg.standing)));
        ctx.get().setPacketHandled(true);
    }
}
