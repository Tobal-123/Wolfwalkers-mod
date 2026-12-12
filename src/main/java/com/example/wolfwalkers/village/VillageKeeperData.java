package com.example.wolfwalkers.village;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/** Remembers, per village, the last time it was seen with people in it (so an empty village is repopulated only after a while). */
public class VillageKeeperData extends SavedData {
    private static final String NAME = "wolfwalkers_villages";
    private final Map<Long, Long> lastSeen = new HashMap<>();

    public static VillageKeeperData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(VillageKeeperData::load, VillageKeeperData::new, NAME);
    }

    /** Game time of the last visit, or {@code now} (and starts counting) the first time this key is seen. */
    public long lastSeen(long key, long now) {
        Long value = this.lastSeen.get(key);
        if (value == null) {
            this.lastSeen.put(key, now);
            this.setDirty();
            return now;
        }
        return value;
    }

    public void touch(long key, long now) {
        Long value = this.lastSeen.get(key);
        if (value == null || now - value >= 1200L) {   // not on every pass: a save every few minutes is plenty
            this.lastSeen.put(key, now);
            this.setDirty();
        }
    }

    public void touchNow(long key, long now) {
        this.lastSeen.put(key, now);
        this.setDirty();
    }

    public static VillageKeeperData load(CompoundTag tag) {
        VillageKeeperData data = new VillageKeeperData();
        long[] pairs = tag.getLongArray("seen");
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            data.lastSeen.put(pairs[i], pairs[i + 1]);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        long[] pairs = new long[this.lastSeen.size() * 2];
        int i = 0;
        for (Map.Entry<Long, Long> entry : this.lastSeen.entrySet()) {
            pairs[i++] = entry.getKey();
            pairs[i++] = entry.getValue();
        }
        tag.putLongArray("seen", pairs);
        return tag;
    }
}
