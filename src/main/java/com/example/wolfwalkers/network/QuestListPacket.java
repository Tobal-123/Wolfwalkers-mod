package com.example.wolfwalkers.network;

import com.example.wolfwalkers.client.QuestLogScreen;
import com.example.wolfwalkers.village.VillagerFavors;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Server -> client: the errands the player has accepted and not handed in yet (see {@link VillagerFavors#journal}), for the
 * "My errands" panel of the conversation screen. Sent when the player asks for it and after giving an errand up.
 */
public class QuestListPacket {
    public record Entry(UUID villager, Component title, Component detail) { }

    public final List<Entry> entries;

    public QuestListPacket(List<Entry> entries) {
        this.entries = entries;
    }

    public static void send(ServerPlayer player) {
        List<Entry> entries = new ArrayList<>();
        for (VillagerFavors.Quest quest : VillagerFavors.journal(player)) {
            entries.add(new Entry(quest.villager(), quest.title(), quest.detail()));
        }
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new QuestListPacket(entries));
    }

    public static void encode(QuestListPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entries.size());
        for (Entry entry : msg.entries) {
            buf.writeUUID(entry.villager());
            buf.writeComponent(entry.title());
            buf.writeComponent(entry.detail());
        }
    }

    public static QuestListPacket decode(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            entries.add(new Entry(buf.readUUID(), buf.readComponent(), buf.readComponent()));
        }
        return new QuestListPacket(entries);
    }

    public static void handle(QuestListPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> QuestLogScreen.questList(msg)));
        ctx.get().setPacketHandled(true);
    }
}
