package com.example.wolfwalkers.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: "show me my errands" (the "My errands" button of the conversation screen). The answer is a {@link QuestListPacket}. */
public class QuestListRequestPacket {
    public QuestListRequestPacket() { }

    public static void encode(QuestListRequestPacket msg, FriendlyByteBuf buf) { }

    public static QuestListRequestPacket decode(FriendlyByteBuf buf) {
        return new QuestListRequestPacket();
    }

    public static void handle(QuestListRequestPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) QuestListPacket.send(player);
        });
        ctx.get().setPacketHandled(true);
    }
}
