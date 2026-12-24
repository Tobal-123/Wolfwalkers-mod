package com.example.wolfwalkers.network;

import com.example.wolfwalkers.WolfwalkersMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetwork {
    private static final String PROTOCOL = "15";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(WolfwalkersMod.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        CHANNEL.registerMessage(0, SetLookPacket.class, SetLookPacket::encode, SetLookPacket::decode, SetLookPacket::handle);
        CHANNEL.registerMessage(1, SyncLookPacket.class, SyncLookPacket::encode, SyncLookPacket::decode, SyncLookPacket::handle);
        CHANNEL.registerMessage(3, WolfOrderPacket.class, WolfOrderPacket::encode, WolfOrderPacket::decode, WolfOrderPacket::handle);
        CHANNEL.registerMessage(4, WolfMenuDataPacket.class, WolfMenuDataPacket::encode, WolfMenuDataPacket::decode, WolfMenuDataPacket::handle);
        CHANNEL.registerMessage(5, TotemActionPacket.class, TotemActionPacket::encode, TotemActionPacket::decode, TotemActionPacket::handle);
        CHANNEL.registerMessage(6, TotemDataPacket.class, TotemDataPacket::encode, TotemDataPacket::decode, TotemDataPacket::handle);
        CHANNEL.registerMessage(7, OpenVillagerTalkPacket.class, OpenVillagerTalkPacket::encode, OpenVillagerTalkPacket::decode, OpenVillagerTalkPacket::handle);
        CHANNEL.registerMessage(8, VillagerTalkPacket.class, VillagerTalkPacket::encode, VillagerTalkPacket::decode, VillagerTalkPacket::handle);
        CHANNEL.registerMessage(9, VillagerReplyPacket.class, VillagerReplyPacket::encode, VillagerReplyPacket::decode, VillagerReplyPacket::handle);
        CHANNEL.registerMessage(10, VillagerTalkClosePacket.class, VillagerTalkClosePacket::encode, VillagerTalkClosePacket::decode, VillagerTalkClosePacket::handle);
        CHANNEL.registerMessage(11, ReputationPacket.class, ReputationPacket::encode, ReputationPacket::decode, ReputationPacket::handle);
        CHANNEL.registerMessage(12, QuestListRequestPacket.class, QuestListRequestPacket::encode, QuestListRequestPacket::decode, QuestListRequestPacket::handle);
        CHANNEL.registerMessage(13, QuestListPacket.class, QuestListPacket::encode, QuestListPacket::decode, QuestListPacket::handle);
        CHANNEL.registerMessage(14, QuestAbandonPacket.class, QuestAbandonPacket::encode, QuestAbandonPacket::decode, QuestAbandonPacket::handle);
        CHANNEL.registerMessage(15, FavorMarkersPacket.class, FavorMarkersPacket::encode, FavorMarkersPacket::decode, FavorMarkersPacket::handle);
        CHANNEL.registerMessage(16, WolfSleepPacket.class, WolfSleepPacket::encode, WolfSleepPacket::decode, WolfSleepPacket::handle);
        CHANNEL.registerMessage(17, ChessStatePacket.class, ChessStatePacket::encode, ChessStatePacket::decode, ChessStatePacket::handle);
        CHANNEL.registerMessage(18, ChessActionPacket.class, ChessActionPacket::encode, ChessActionPacket::decode, ChessActionPacket::handle);
        CHANNEL.registerMessage(19, ChessSeatPacket.class, ChessSeatPacket::encode, ChessSeatPacket::decode, ChessSeatPacket::handle);
        CHANNEL.registerMessage(20, WolfVariantPacket.class, WolfVariantPacket::encode, WolfVariantPacket::decode, WolfVariantPacket::handle);
    }
}
