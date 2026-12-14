package com.example.wolfwalkers.network;

import com.example.wolfwalkers.village.VillagerFavors;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** Client -> server: the player gives up the errand they carry from this villager (see {@link VillagerFavors#abandon}). */
public class QuestAbandonPacket {
    public final UUID villager;

    public QuestAbandonPacket(UUID villager) {
        this.villager = villager;
    }

    public static void encode(QuestAbandonPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.villager);
    }

    public static QuestAbandonPacket decode(FriendlyByteBuf buf) {
        return new QuestAbandonPacket(buf.readUUID());
    }

    public static void handle(QuestAbandonPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            VillagerFavors.abandon(player, msg.villager);
            QuestListPacket.send(player);           // always answer with the real list, so the screen never shows a stale one
        });
        ctx.get().setPacketHandled(true);
    }
}
