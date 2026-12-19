package com.example.wolfwalkers.village;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.UUID;

/**
 * Per-dimension memory of the villages:
 *  - the last time each one was seen with people in it (so an empty village is repopulated only after a while);
 *  - the population recovery that follows a lost raid (start, target and how many came back so far);
 *  - when each village last had a raid and when it was last rolled for one (the raid dice are per village);
 *  - the quest givers that died (so a player who was offline at the time loses the errand on login).
 *
 * Every key is optional in the saved file, so worlds saved before these fields existed load as they were.
 */
public class VillageKeeperData extends SavedData {
    private static final String NAME = "wolfwalkers_villages";
    private static final int MAX_FALLEN = 2048;

    private final Map<Long, Long> lastSeen = new HashMap<>();
    /** village key -> {start tick, target population, spawned so far} */
    private final Map<Long, long[]> recovery = new HashMap<>();
    private final Map<Long, Long> lastRoll = new HashMap<>();
    private final Map<Long, Long> lastRaid = new HashMap<>();
    private final LinkedHashSet<UUID> fallenGivers = new LinkedHashSet<>();

    public static VillageKeeperData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(VillageKeeperData::load, VillageKeeperData::new, NAME);
    }

    // ---------------------------------------------------------------- last seen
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

    // ---------------------------------------------------------------- recovery after a lost raid
    /** A lost raid emptied this village: its people come back little by little (see VillageKeeper). */
    public void startRecovery(long key, long now, int target) {
        long[] old = this.recovery.get(key);
        int wanted = old == null ? target : (int) Math.max(target, old[1]);
        this.recovery.put(key, new long[]{now, wanted, 0L});
        this.setDirty();
    }

    @Nullable
    public long[] recovery(long key) {
        return this.recovery.get(key);
    }

    public void addRecovered(long key, int count) {
        long[] r = this.recovery.get(key);
        if (r == null || count <= 0) return;
        r[2] += count;
        this.setDirty();
    }

    public void endRecovery(long key) {
        if (this.recovery.remove(key) != null) this.setDirty();
    }

    // ---------------------------------------------------------------- raid dice, per village
    /** True (and the roll is spent) when this village has not been rolled for during the last {@code gap} ticks. */
    public boolean rollDue(long key, long now, long gap) {
        Long last = this.lastRoll.get(key);
        if (last != null && now - last < gap) return false;
        this.lastRoll.put(key, now);
        this.setDirty();
        return true;
    }

    public boolean raidCooledDown(long key, long now, long cooldown) {
        Long last = this.lastRaid.get(key);
        return last == null || now - last >= cooldown;
    }

    public void markRaid(long key, long now) {
        this.lastRaid.put(key, now);
        this.lastRoll.put(key, now);
        this.setDirty();
    }

    // ---------------------------------------------------------------- dead quest givers
    public void addFallenGiver(UUID id) {
        this.fallenGivers.remove(id);
        this.fallenGivers.add(id);
        while (this.fallenGivers.size() > MAX_FALLEN) {
            var it = this.fallenGivers.iterator();
            it.next();
            it.remove();
        }
        this.setDirty();
    }

    public boolean isFallenGiver(UUID id) {
        return this.fallenGivers.contains(id);
    }

    // ---------------------------------------------------------------- save / load
    public static VillageKeeperData load(CompoundTag tag) {
        VillageKeeperData data = new VillageKeeperData();
        long[] pairs = tag.getLongArray("seen");
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            data.lastSeen.put(pairs[i], pairs[i + 1]);
        }
        long[] rec = tag.getLongArray("recovery");
        for (int i = 0; i + 3 < rec.length; i += 4) {
            data.recovery.put(rec[i], new long[]{rec[i + 1], rec[i + 2], rec[i + 3]});
        }
        readPairs(tag.getLongArray("rolls"), data.lastRoll);
        readPairs(tag.getLongArray("raids"), data.lastRaid);
        long[] fallen = tag.getLongArray("fallen");
        for (int i = 0; i + 1 < fallen.length; i += 2) {
            data.fallenGivers.add(new UUID(fallen[i], fallen[i + 1]));
        }
        return data;
    }

    private static void readPairs(long[] pairs, Map<Long, Long> into) {
        for (int i = 0; i + 1 < pairs.length; i += 2) into.put(pairs[i], pairs[i + 1]);
    }

    private static long[] writePairs(Map<Long, Long> map) {
        long[] out = new long[map.size() * 2];
        int i = 0;
        for (Map.Entry<Long, Long> e : map.entrySet()) {
            out[i++] = e.getKey();
            out[i++] = e.getValue();
        }
        return out;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLongArray("seen", writePairs(this.lastSeen));
        long[] rec = new long[this.recovery.size() * 4];
        int i = 0;
        for (Map.Entry<Long, long[]> e : this.recovery.entrySet()) {
            rec[i++] = e.getKey();
            rec[i++] = e.getValue()[0];
            rec[i++] = e.getValue()[1];
            rec[i++] = e.getValue()[2];
        }
        tag.putLongArray("recovery", rec);
        tag.putLongArray("rolls", writePairs(this.lastRoll));
        tag.putLongArray("raids", writePairs(this.lastRaid));
        long[] fallen = new long[this.fallenGivers.size() * 2];
        int j = 0;
        for (UUID id : this.fallenGivers) {
            fallen[j++] = id.getMostSignificantBits();
            fallen[j++] = id.getLeastSignificantBits();
        }
        tag.putLongArray("fallen", fallen);
        return tag;
    }
}
