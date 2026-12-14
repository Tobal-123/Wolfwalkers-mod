package com.example.wolfwalkers.network;

import com.example.wolfwalkers.entity.WolfwalkerNpc;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: what the player picked in the villager menu (0 = talk, 1 = trade). */
public class NpcActionPacket {
    public static final int TALK = 0;
    public static final int TRADE = 1;

    private final int entityId;
    private final int action;

    public NpcActionPacket(int entityId, int action) {
        this.entityId = entityId;
        this.action = action;
    }

    public static void encode(NpcActionPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeByte(msg.action);
    }

    public static NpcActionPacket decode(FriendlyByteBuf buf) {
        return new NpcActionPacket(buf.readVarInt(), buf.readByte());
    }

    public static void handle(NpcActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            Entity entity = player.level().getEntity(msg.entityId);
            if (entity instanceof WolfwalkerNpc npc && npc.isAlive() && player.distanceToSqr(npc) < 64.0D) {
                if (msg.action == TRADE) npc.startTrading(player);
                else npc.talk(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
