package com.example.wolfwalkers.network;

import com.example.wolfwalkers.village.VillagerHold;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client -> server: the conversation screen was closed, so the villager may walk again (see {@link VillagerHold}).
 * It is also sent with {@code keepAlive} while the screen stays open, so a long chat never times the hold out.
 */
public class VillagerTalkClosePacket {
    public final int entityId;
    public final boolean keepAlive;

    public VillagerTalkClosePacket(int entityId, boolean keepAlive) {
        this.entityId = entityId;
        this.keepAlive = keepAlive;
    }

    public static void encode(VillagerTalkClosePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeBoolean(msg.keepAlive);
    }

    public static VillagerTalkClosePacket decode(FriendlyByteBuf buf) {
        return new VillagerTalkClosePacket(buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(VillagerTalkClosePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !(player.level().getEntity(msg.entityId) instanceof AbstractVillager villager)) return;
            if (msg.keepAlive) {
                if (VillagerHold.isHeld(villager) && player.distanceToSqr(villager) <= 64.0D) VillagerHold.hold(player, villager);
            } else {
                VillagerHold.release(villager);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
