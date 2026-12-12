package com.example.wolfwalkers.network;

import com.example.wolfwalkers.pack.WolfOrder;
import com.example.wolfwalkers.pack.WolfPackData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

/** Client -> server: an order picked in the wolf menu (order = -1 only asks for fresh data). */
public class WolfOrderPacket {
    public static final int TALK = 11, BREED = 12, NO_BREED = 13;
    private final int entityId;
    private final int order;

    public WolfOrderPacket(int entityId, int order) {
        this.entityId = entityId;
        this.order = order;
    }

    public static void encode(WolfOrderPacket m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.entityId);
        buf.writeByte(m.order);
    }

    public static WolfOrderPacket decode(FriendlyByteBuf buf) {
        return new WolfOrderPacket(buf.readVarInt(), buf.readByte());
    }

    /** The hearts are showing: "breed" sends the wolf to the nearest partner that is also in love; "do not breed" ends the mood. */
    private static void breed(ServerPlayer player, Wolf wolf, boolean breed) {
        if (!wolf.isInLove()) return;
        if (!breed) {
            wolf.resetLove();
            player.displayClientMessage(Component.translatable("message.wolfwalkers.breed.cancel", wolf.getDisplayName()), true);
            return;
        }
        Wolf partner = player.serverLevel().getEntitiesOfClass(Wolf.class, wolf.getBoundingBox().inflate(24.0D),
                        w -> w != wolf && w.isAlive() && w.isInLove() && w.isOwnedBy(player)).stream()
                .min(java.util.Comparator.comparingDouble(wolf::distanceToSqr)).orElse(null);
        if (partner == null) {
            player.displayClientMessage(Component.translatable("message.wolfwalkers.breed.nopartner", wolf.getDisplayName()), true);
            return;
        }
        wolf.setOrderedToSit(false);
        partner.setOrderedToSit(false);
        wolf.getNavigation().moveTo(partner, 1.1D);                // they meet; the normal breeding does the rest
        partner.getNavigation().moveTo(wolf, 1.1D);
        player.displayClientMessage(Component.translatable("message.wolfwalkers.breed.go", wolf.getDisplayName(), partner.getDisplayName()), true);
    }

    public static void handle(WolfOrderPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            Entity e = player.level().getEntity(msg.entityId);
            // the server re-checks everything: it exists, it is a wolf, it is the sender's, and it is close
            if (!(e instanceof Wolf wolf) || !wolf.isAlive() || !wolf.isOwnedBy(player) || player.distanceToSqr(wolf) > 64.0D) return;
            WolfPackData.Pack pack = WolfPackData.get(player.serverLevel()).packOf(wolf.getUUID());

            if (msg.order == BREED || msg.order == NO_BREED) {
                breed(player, wolf, msg.order == BREED);
            } else if (msg.order == TALK) {
                com.example.wolfwalkers.pack.WolfTalk.talk(player, wolf);
            } else if (msg.order >= 0 && msg.order < WolfOrder.values().length) {
                WolfOrder order = WolfOrder.values()[msg.order];
                if (order == WolfOrder.RETURN && !WolfOrder.hasHome(wolf)) {
                    // no totem, no home: the owner's house is not a home, only a Totem of Wisdom is
                    player.displayClientMessage(Component.translatable("message.wolfwalkers.order.no_home", wolf.getDisplayName()), true);
                    ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), WolfMenuDataPacket.of(wolf, pack));
                    return;
                }
                WolfOrder.apply(wolf, order);
                player.displayClientMessage(Component.translatable("message.wolfwalkers.order." + order.name().toLowerCase(),
                        wolf.getDisplayName()), true);
            }
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), WolfMenuDataPacket.of(wolf, pack));
        });
        ctx.get().setPacketHandled(true);
    }
}
