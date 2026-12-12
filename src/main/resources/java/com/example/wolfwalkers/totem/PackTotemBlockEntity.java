package com.example.wolfwalkers.totem;

import com.example.wolfwalkers.pack.WolfOrder;
import com.example.wolfwalkers.pack.WolfPackData;
import com.example.wolfwalkers.pack.WolfTalk;
import com.example.wolfwalkers.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Remembers whose totem it is and greets the owner
 * when they come home. The progress itself lives with the player's pack data (see WolfPackData.Progress).
 */
public class PackTotemBlockEntity extends BlockEntity {
    private static final long AWAY = 1800L;            // 90 s away counts as "coming home"

    @Nullable private UUID owner;
    private String ownerName = "";
    // runtime only
    private long ownerLastNear = Long.MIN_VALUE / 2;
    private final List<long[]> pending = new ArrayList<>();      // {wolf-id order, due tick}
    private final List<UUID> pendingWolves = new ArrayList<>();

    public PackTotemBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PACK_TOTEM.get(), pos, state);
    }

    @Nullable public UUID getOwner() { return owner; }
    public String getOwnerName() { return ownerName; }

    public void setOwner(UUID owner, String name) {
        this.owner = owner;
        this.ownerName = name;
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PackTotemBlockEntity be) {
        if (be.owner == null || !(level instanceof ServerLevel sl)) return;
        long now = level.getGameTime();
        if (!be.pending.isEmpty()) be.runPending(sl, now);
        // everything else once every 2 seconds, spread over the totems by position
        if (Math.floorMod(now + pos.asLong(), 40L) != 0L) return;
        TotemLogic.pulse(sl, pos, be.owner);
        be.checkArrival(sl, pos, now);
    }

    /** The owner walks up to the totem after being away: the wolves bound to it come and greet. */
    private void checkArrival(ServerLevel level, BlockPos pos, long now) {
        Player player = level.getPlayerByUUID(owner);
        if (player == null || player.distanceToSqr(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D) > 12.0D * 12.0D) return;
        boolean arrived = now - ownerLastNear > AWAY;
        ownerLastNear = now;
        if (!arrived) return;
        WolfPackData.Pack pack = WolfPackData.get(level).packOfOwner(owner);
        if (pack == null) return;
        int n = 0;
        for (Wolf w : pack.loadedWolves()) {
            if (n >= 6 || !w.isAlive() || !WolfBinding.isBoundTo(w, pos) || w.distanceToSqr(player) > 32.0D * 32.0D) continue;
            pendingWolves.add(w.getUUID());
            pending.add(new long[]{n, now + 10L + n * 14L + w.getRandom().nextInt(10)});
            if (!w.isOrderedToSit() && w.distanceToSqr(player) > 9.0D) w.getNavigation().moveTo(player, 1.2D);   // they run to greet
            n++;
        }
    }

    private void runPending(ServerLevel level, long now) {
        Player player = owner == null ? null : level.getPlayerByUUID(owner);
        Iterator<long[]> it = pending.iterator();
        Iterator<UUID> ids = pendingWolves.iterator();
        while (it.hasNext()) {
            long[] p = it.next();
            UUID id = ids.next();
            if (now < p[1]) continue;
            it.remove();
            ids.remove();
            if (player == null) continue;
            if (level.getEntity(id) instanceof Wolf wolf && wolf.isAlive()) {
                WolfTalk.greetOwner(player, wolf);
                level.broadcastEntityEvent(wolf, (byte) 7);             // hearts
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (owner != null) {
            tag.putUUID("Owner", owner);
            tag.putString("OwnerName", ownerName);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
    }
}
