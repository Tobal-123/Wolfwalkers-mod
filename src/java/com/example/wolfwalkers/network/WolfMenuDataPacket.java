package com.example.wolfwalkers.network;

import com.example.wolfwalkers.client.WolfMenuScreen;
import com.example.wolfwalkers.pack.WolfNeeds;
import com.example.wolfwalkers.pack.WolfOrder;
import com.example.wolfwalkers.pack.WolfPackData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** Server -> client: everything the wolf menu shows. Sent when the menu opens, after every order, and on refresh. */
public class WolfMenuDataPacket {
    public final int entityId;
    public final float health, maxHealth;
    public final int hunger, thirst, energy, company;
    public final int order;
    public final int packSize;       // 0 = no pack
    public final boolean hasHome;
    public final boolean inLove;     // hearts are showing: the wolf is ready to breed

    public WolfMenuDataPacket(int entityId, float health, float maxHealth, int hunger, int thirst, int energy,
                              int company, int order, int packSize, boolean hasHome, boolean inLove) {
        this.entityId = entityId;
        this.health = health;
        this.maxHealth = maxHealth;
        this.hunger = hunger;
        this.thirst = thirst;
        this.energy = energy;
        this.company = company;
        this.order = order;
        this.packSize = packSize;
        this.hasHome = hasHome;
        this.inLove = inLove;
    }

    public static WolfMenuDataPacket of(Wolf wolf, @Nullable WolfPackData.Pack pack) {
        return new WolfMenuDataPacket(wolf.getId(), wolf.getHealth(), wolf.getMaxHealth(),
                WolfNeeds.hunger(wolf), WolfNeeds.thirst(wolf), WolfNeeds.energy(wolf), WolfNeeds.company(wolf),
                WolfOrder.of(wolf).ordinal(), pack == null ? 0 : pack.size(), WolfOrder.hasHome(wolf), wolf.isInLove());
    }

    public static void encode(WolfMenuDataPacket m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.entityId);
        buf.writeFloat(m.health);
        buf.writeFloat(m.maxHealth);
        buf.writeByte(m.hunger);
        buf.writeByte(m.thirst);
        buf.writeByte(m.energy);
        buf.writeByte(m.company);
        buf.writeByte(m.order);
        buf.writeVarInt(m.packSize);
        buf.writeBoolean(m.hasHome);
        buf.writeBoolean(m.inLove);
    }

    public static WolfMenuDataPacket decode(FriendlyByteBuf buf) {
        return new WolfMenuDataPacket(buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readByte(), buf.readByte(),
                buf.readByte(), buf.readByte(), buf.readByte(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean());
    }

    public static void handle(WolfMenuDataPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> WolfMenuScreen.receive(msg)));
        ctx.get().setPacketHandled(true);
    }
}
