package com.example.wolfwalkers.trader;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Memoria por dimensión de los comerciantes, para que no aparezcan sin parar ni se acumulen en una misma aldea:
 * cuándo recibió cada aldea su última visita, qué visitas siguen activas, cuándo salió el último comerciante y dónde
 * está la aldea "de origen" de cada una (se busca una vez y se recuerda: es la parte cara).
 */
public class TraderData extends SavedData {
    private static final String NAME = "wolfwalkers_traders";

    private final Map<Long, Long> lastVisit = new HashMap<>();
    private final Map<Long, Long> activeUntil = new HashMap<>();
    /** aldea -> {posición de origen empaquetada o Long.MIN_VALUE si no hay, tick de la búsqueda} */
    private final Map<Long, long[]> origins = new HashMap<>();
    private long lastSpawn = Long.MIN_VALUE / 2;

    public static TraderData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TraderData::load, TraderData::new, NAME);
    }

    public long lastSpawn() { return lastSpawn; }

    public long lastVisit(long village, long fallback) {
        return lastVisit.getOrDefault(village, fallback);
    }

    public boolean isActive(long village, long now) {
        return activeUntil.getOrDefault(village, 0L) > now;
    }

    public int activeCount(long now) {
        int n = 0;
        for (long until : activeUntil.values()) if (until > now) n++;
        return n;
    }

    public void recordVisit(long village, long now, long activeTicks) {
        lastVisit.put(village, now);
        activeUntil.put(village, now + activeTicks);
        lastSpawn = now;
        activeUntil.values().removeIf(until -> until <= now - 240_000L);   // limpieza de lo muy viejo
        setDirty();
    }

    @Nullable
    public long[] origin(long village) {
        return origins.get(village);
    }

    public void setOrigin(long village, long packedOrNone, long now) {
        origins.put(village, new long[]{packedOrNone, now});
        setDirty();
    }

    // ------------------------------------------------------------------ disco
    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLong("LastSpawn", lastSpawn);
        ListTag list = new ListTag();
        for (Map.Entry<Long, Long> e : lastVisit.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putLong("V", e.getKey());
            c.putLong("Last", e.getValue());
            c.putLong("Until", activeUntil.getOrDefault(e.getKey(), 0L));
            long[] o = origins.get(e.getKey());
            if (o != null) c.putLongArray("Origin", o);
            list.add(c);
        }
        for (Map.Entry<Long, long[]> e : origins.entrySet()) {
            if (lastVisit.containsKey(e.getKey())) continue;
            CompoundTag c = new CompoundTag();
            c.putLong("V", e.getKey());
            c.putLongArray("Origin", e.getValue());
            list.add(c);
        }
        tag.put("Villages", list);
        return tag;
    }

    public static TraderData load(CompoundTag tag) {
        TraderData d = new TraderData();
        if (tag.contains("LastSpawn")) d.lastSpawn = tag.getLong("LastSpawn");
        for (Tag t : tag.getList("Villages", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            long v = c.getLong("V");
            if (c.contains("Last")) {
                d.lastVisit.put(v, c.getLong("Last"));
                d.activeUntil.put(v, c.getLong("Until"));
            }
            long[] o = c.getLongArray("Origin");
            if (o.length == 2) d.origins.put(v, o);
        }
        return d;
    }
}
