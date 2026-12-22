package com.example.wolfwalkers.tavern;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Quién ha alquilado cada cama y hasta cuándo (hora del mundo). Se guarda por dimensión. */
final class TavernRentals extends SavedData {
    private record Rental(UUID player, long until) { }

    private final Map<BlockPos, Rental> rentals = new HashMap<>();

    static TavernRentals of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TavernRentals::load, TavernRentals::new, "wolfwalkers_tavern_rooms");
    }

    private Rental active(ServerLevel level, BlockPos bed) {
        Rental r = rentals.get(bed);
        if (r == null) return null;
        long left = r.until() - level.getDayTime();
        return left > 0 && left <= 48_000L ? r : null;       // el tope cubre un /time hacia atrás
    }

    boolean isFree(ServerLevel level, BlockPos bed) { return active(level, bed) == null; }

    boolean isRentedBy(ServerLevel level, BlockPos bed, UUID player) {
        Rental r = active(level, bed);
        return r != null && r.player().equals(player);
    }

    /** Una noche: hasta poco después del próximo amanecer. */
    void rent(ServerLevel level, BlockPos bed, UUID player) {
        long until = (level.getDayTime() / 24_000L + 1L) * 24_000L + 1_000L;
        rentals.put(bed.immutable(), new Rental(player, until));
        setDirty();
    }

    void end(BlockPos bed, UUID player) {
        Rental r = rentals.get(bed);
        if (r != null && r.player().equals(player)) {
            rentals.remove(bed);
            setDirty();
        }
    }

    private static TavernRentals load(CompoundTag tag) {
        TavernRentals data = new TavernRentals();
        for (Tag t : tag.getList("Rooms", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            data.rentals.put(BlockPos.of(c.getLong("Bed")), new Rental(c.getUUID("Player"), c.getLong("Until")));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        rentals.forEach((bed, r) -> {
            CompoundTag c = new CompoundTag();
            c.putLong("Bed", bed.asLong());
            c.putUUID("Player", r.player());
            c.putLong("Until", r.until());
            list.add(c);
        });
        tag.put("Rooms", list);
        return tag;
    }
}
