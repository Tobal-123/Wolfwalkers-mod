package com.example.wolfwalkers.network;

import com.example.wolfwalkers.client.TotemScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client: what the totem menu shows. Sent when it opens and after every action. */
public class TotemDataPacket {
    public final BlockPos pos;
    public final int wolves, level, claimedMask, fallen, reviveLeftTicks;
    public final boolean isOwner;
    public final String ownerName;

    public TotemDataPacket(BlockPos pos, int wolves, int level, int claimedMask, int fallen, int reviveLeftTicks,
                           boolean isOwner, String ownerName) {
        this.pos = pos;
        this.wolves = wolves;
        this.level = level;
        this.claimedMask = claimedMask;
        this.fallen = fallen;
        this.reviveLeftTicks = reviveLeftTicks;
        this.isOwner = isOwner;
        this.ownerName = ownerName;
    }

    public static void encode(TotemDataPacket m, FriendlyByteBuf buf) {
        buf.writeBlockPos(m.pos);
        buf.writeVarInt(m.wolves);
        buf.writeVarInt(m.level);
        buf.writeVarInt(m.claimedMask);
        buf.writeVarInt(m.fallen);
        buf.writeVarInt(m.reviveLeftTicks);
        buf.writeBoolean(m.isOwner);
        buf.writeUtf(m.ownerName, 64);
    }

    public static TotemDataPacket decode(FriendlyByteBuf buf) {
        return new TotemDataPacket(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readBoolean(), buf.readUtf(64));
    }

    public static void handle(TotemDataPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TotemScreen.receive(msg)));
        ctx.get().setPacketHandled(true);
    }
}
