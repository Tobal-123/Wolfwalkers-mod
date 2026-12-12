package com.example.wolfwalkers.network;

import com.example.wolfwalkers.client.TotemScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Server -> client: what the totem menu shows. Sent when it opens and after every action. */
public class TotemDataPacket {
    public final BlockPos pos;
    public final int wolves, level, claimedMask, fallen, reviveLeftTicks;
    public final boolean isOwner;
    public final String ownerName;
    public final List<WolfInfo> bound;

    /** One wolf bound to this totem, as last seen (percentages 0-100). */
    public record WolfInfo(String name, int health, int hunger, int thirst, int energy, int company,
                           boolean loaded, int x, int y, int z, int ageSeconds, int homeDistance, boolean atHome, int order) { }

    public TotemDataPacket(BlockPos pos, int wolves, int level, int claimedMask, int fallen, int reviveLeftTicks,
                           boolean isOwner, String ownerName, List<WolfInfo> bound) {
        this.pos = pos;
        this.wolves = wolves;
        this.level = level;
        this.claimedMask = claimedMask;
        this.fallen = fallen;
        this.reviveLeftTicks = reviveLeftTicks;
        this.isOwner = isOwner;
        this.ownerName = ownerName;
        this.bound = bound;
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
        buf.writeVarInt(m.bound.size());
        for (WolfInfo w : m.bound) {
            buf.writeUtf(w.name(), 48);
            buf.writeByte(w.health());
            buf.writeByte(w.hunger());
            buf.writeByte(w.thirst());
            buf.writeByte(w.energy());
            buf.writeByte(w.company());
            buf.writeBoolean(w.loaded());
            buf.writeInt(w.x());
            buf.writeInt(w.y());
            buf.writeInt(w.z());
            buf.writeVarInt(w.ageSeconds());
            buf.writeVarInt(w.homeDistance());
            buf.writeBoolean(w.atHome());
            buf.writeByte(w.order());
        }
    }

    public static TotemDataPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        int wolves = buf.readVarInt(), level = buf.readVarInt(), mask = buf.readVarInt(), fallen = buf.readVarInt(), left = buf.readVarInt();
        boolean isOwner = buf.readBoolean();
        String name = buf.readUtf(64);
        int n = buf.readVarInt();
        List<WolfInfo> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            list.add(new WolfInfo(buf.readUtf(48), buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(),
                    buf.readBoolean(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readVarInt(), buf.readVarInt(),
                    buf.readBoolean(), buf.readByte()));
        }
        return new TotemDataPacket(pos, wolves, level, mask, fallen, left, isOwner, name, list);
    }

    public static void handle(TotemDataPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TotemScreen.receive(msg)));
        ctx.get().setPacketHandled(true);
    }
}
