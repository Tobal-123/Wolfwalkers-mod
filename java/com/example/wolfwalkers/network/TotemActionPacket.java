package com.example.wolfwalkers.network;

import com.example.wolfwalkers.totem.PackTotemBlockEntity;
import com.example.wolfwalkers.totem.TotemLogic;
import com.example.wolfwalkers.totem.TotemPower;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client -> server: claim a power (action 0-4), call back a fallen wolf (10), locate wolf number i of the list
 * (20 + i), send wolf number i home (40 + i), locate all (61), send all home (60), or just refresh (-1).
 */
public class TotemActionPacket {
    public static final int REVIVE = 10;
    public static final int LOCATE = 20, RECALL = 40, RECALL_ALL = 60, LOCATE_ALL = 61;
    private final BlockPos pos;
    private final int action;

    public TotemActionPacket(BlockPos pos, int action) {
        this.pos = pos;
        this.action = action;
    }

    public static void encode(TotemActionPacket m, FriendlyByteBuf buf) {
        buf.writeBlockPos(m.pos);
        buf.writeByte(m.action);
    }

    public static TotemActionPacket decode(FriendlyByteBuf buf) {
        return new TotemActionPacket(buf.readBlockPos(), buf.readByte());
    }

    public static void handle(TotemActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D, msg.pos.getZ() + 0.5D) > 64.0D) return;
            if (!(player.level().getBlockEntity(msg.pos) instanceof PackTotemBlockEntity be) || be.getOwner() == null) return;
            // only the keeper of the totem can act on it; anyone can look
            if (be.getOwner().equals(player.getUUID())) {
                if (msg.action >= 0 && msg.action < TotemPower.values().length) {
                    TotemLogic.claim(player, TotemPower.values()[msg.action]);
                } else if (msg.action == REVIVE) {
                    TotemLogic.revive(player, msg.pos);
                } else if (msg.action >= LOCATE && msg.action < LOCATE + 20) {
                    TotemLogic.locate(player, msg.pos, msg.action - LOCATE);
                } else if (msg.action >= RECALL && msg.action < RECALL + 20) {
                    TotemLogic.recall(player, msg.pos, msg.action - RECALL);
                } else if (msg.action == LOCATE_ALL) {
                    TotemLogic.locateAll(player, msg.pos);
                } else if (msg.action == RECALL_ALL) {
                    TotemLogic.recallAll(player, msg.pos);
                }
            }
            TotemLogic.sendData(player, msg.pos, be.getOwner(), be.getOwnerName());
        });
        ctx.get().setPacketHandled(true);
    }
}
