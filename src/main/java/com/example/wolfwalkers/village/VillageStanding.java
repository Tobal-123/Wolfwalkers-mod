package com.example.wolfwalkers.village;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What the people of ONE village think of ONE player: a number from -100 (outcast) to +100 (beloved).
 *
 * It moves with what the player does: favours and kind chats raise it, hurting or killing villagers (or the golem that
 * protects them) lowers it. It is the "reputation" half of the favour system (see {@link VillagerFavors}); the other half
 * is each villager's own opinion of wolfwalkers (see {@link VillagerOpinions}).
 *
 * It also drifts back to neutral on its own, so good relations have to be kept up: a positive standing loses 1 point every
 * two days nobody does anything for the village, and a bad one is forgiven at 1 point a day. The decay is worked out when
 * the value is read or changed, never on a timer.
 *
 * Villages are told apart with the same key the village keeper uses (the chunk where the village structure starts).
 * A villager that is not inside any village structure (a trading hall, say) uses a 64x64 block region instead.
 */
public class VillageStanding extends SavedData {
    public static final int MIN = -100;
    public static final int MAX = 100;
    /** At or below this the red bar is "full": the village despises the player (see {@link ReputationEvents}). */
    public static final int HATED_AT = -90;
    /** At or above this the green bar is "full": the village adores the player. */
    public static final int ADORED_AT = 90;
    private static final String NAME = "wolfwalkers_standing";
    private static final long DAY = 24000L;

    private static final class Entry {
        final int value;
        final long time;

        Entry(int value, long time) {
            this.value = value;
            this.time = time;
        }
    }

    private final Map<String, Entry> entries = new HashMap<>();

    // ---------------------------------------------------------------- lookup
    public static VillageStanding get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(VillageStanding::load, VillageStanding::new, NAME);
    }

    /** "v&lt;chunk&gt;" for a village, or "r&lt;x&gt;_&lt;z&gt;" (64-block cell) for a villager that lives outside any. */
    public static String villageKey(ServerLevel level, BlockPos pos) {
        Long village = VillageKeeper.villageAt(level, pos);
        return village != null ? "v" + village : "r" + (pos.getX() >> 6) + "_" + (pos.getZ() >> 6);
    }

    /** The standing of this player where this position is (-100..100). */
    public static int of(ServerLevel level, UUID player, BlockPos pos) {
        return get(level).value(player, villageKey(level, pos), level.getGameTime());
    }

    /** Adds (or takes away) points where this position is, and returns the new standing. */
    public static int change(ServerLevel level, UUID player, BlockPos pos, int delta) {
        return get(level).add(player, villageKey(level, pos), delta, level.getGameTime());
    }

    /** Like {@link #change} for a gain that stops at a ceiling (small talk alone can only take you so far). */
    public static int changeUpTo(ServerLevel level, UUID player, BlockPos pos, int delta, int ceiling) {
        VillageStanding book = get(level);
        String village = villageKey(level, pos);
        long now = level.getGameTime();
        int current = book.value(player, village, now);
        return current >= ceiling ? current : book.add(player, village, Math.min(delta, ceiling - current), now);
    }

    // ---------------------------------------------------------------- the numbers
    public int value(UUID player, String village, long now) {
        Entry entry = this.entries.get(key(player, village));
        return entry == null ? 0 : decayed(entry, now);
    }

    public int add(UUID player, String village, int delta, long now) {
        String key = key(player, village);
        Entry entry = this.entries.get(key);
        int current = entry == null ? 0 : decayed(entry, now);
        // a village that despises you does not forgive easily: what you earn back counts half
        if (delta > 0 && current <= HATED_AT) delta = Math.max(1, delta / 2);
        int next = Math.max(MIN, Math.min(MAX, current + delta));
        if (next == 0) {
            this.entries.remove(key);
        } else {
            this.entries.put(key, new Entry(next, now));
        }
        this.setDirty();
        return next;
    }

    private static String key(UUID player, String village) {
        return player + "/" + village;
    }

    private static int decayed(Entry entry, long now) {
        long days = Math.max(0L, now - entry.time) / DAY;
        if (days == 0L) return entry.value;
        if (entry.value > 0) return (int) Math.max(0L, entry.value - days / 2L);
        // a despised player is forgiven twice as slowly (1 point every 2 days instead of 1 a day)
        long forgiven = entry.value <= HATED_AT ? days / 2L : days;
        return (int) Math.min(0L, entry.value + forgiven);
    }

    public static boolean isHated(int value) {
        return value <= HATED_AT;
    }

    public static boolean isAdored(int value) {
        return value >= ADORED_AT;
    }

    /** The worst standing this player has in ANY village (0 if nobody holds a grudge). Used to decide on angry raids. */
    public int worst(UUID player, long now) {
        String prefix = player + "/";
        int worst = 0;
        for (Map.Entry<String, Entry> entry : this.entries.entrySet()) {
            if (entry.getKey().startsWith(prefix)) worst = Math.min(worst, decayed(entry.getValue(), now));
        }
        return worst;
    }

    /**
     * 0 outcast (-100..-41), 1 frowned upon (-40..-11), 2 stranger (-10..14), 3 acquaintance (15..39),
     * 4 esteemed (40..69), 5 beloved (70..100). The conversation screen turns it into a word.
     */
    public static int tier(int value) {
        if (value <= -41) return 0;
        if (value <= -11) return 1;
        if (value <= 14) return 2;
        if (value <= 39) return 3;
        if (value <= 69) return 4;
        return 5;
    }

    // ---------------------------------------------------------------- saving
    public static VillageStanding load(CompoundTag tag) {
        VillageStanding data = new VillageStanding();
        CompoundTag all = tag.getCompound("standing");
        for (String key : all.getAllKeys()) {
            CompoundTag item = all.getCompound(key);
            data.entries.put(key, new Entry(item.getInt("v"), item.getLong("t")));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag all = new CompoundTag();
        for (Map.Entry<String, Entry> entry : this.entries.entrySet()) {
            CompoundTag item = new CompoundTag();
            item.putInt("v", entry.getValue().value);
            item.putLong("t", entry.getValue().time);
            all.put(entry.getKey(), item);
        }
        tag.put("standing", all);
        return tag;
    }
}
