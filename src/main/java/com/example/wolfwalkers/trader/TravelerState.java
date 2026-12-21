package com.example.wolfwalkers.trader;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Todo lo que un comerciante recuerda de su viaje. Se guarda con la entidad. */
public final class TravelerState {
    public enum Phase { TRAVEL, NIGHT_CAMP, STAY, DEPART }

    public Phase phase = Phase.TRAVEL;
    /** Centro de la aldea de destino. {@code null} solo si lo generó un huevo: entonces acampa donde está. */
    @Nullable public BlockPos destination;
    /** Centro de la aldea de origen, si se encontró una (si no, viene "de lejos"). */
    @Nullable public BlockPos origin;
    @Nullable public BlockPos departTarget;
    public long startTick, phaseTick;

    // la carpa: posiciones y bloques puestos, para poder recogerla sin tocar nada más
    public final List<Long> tentPos = new ArrayList<>();
    public final List<String> tentBlocks = new ArrayList<>();
    @Nullable public BlockPos tentSpot, stallSpot, campCenter;
    public long noTentUntil;
    /** La taberna donde pasa esta noche (en lugar de plantar carpa), si había una cerca. */
    @Nullable public BlockPos tavern;
    public boolean tavernChecked;

    // solo en memoria
    public double lastX = Double.NaN, lastZ;
    public int stuck, detour;

    public boolean hasTent() {
        return !tentPos.isEmpty();
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("Phase", phase.name());
        put(t, "Dest", destination);
        put(t, "Origin", origin);
        put(t, "Depart", departTarget);
        put(t, "TentSpot", tentSpot);
        put(t, "StallSpot", stallSpot);
        put(t, "Camp", campCenter);
        put(t, "Tavern", tavern);
        t.putLong("Start", startTick);
        t.putLong("PhaseTick", phaseTick);
        t.putLong("NoTentUntil", noTentUntil);
        long[] pos = new long[tentPos.size()];
        for (int i = 0; i < pos.length; i++) pos[i] = tentPos.get(i);
        t.put("TentPos", new LongArrayTag(pos));
        ListTag ids = new ListTag();
        for (String id : tentBlocks) ids.add(StringTag.valueOf(id));
        t.put("TentBlocks", ids);
        return t;
    }

    public static TravelerState load(CompoundTag t) {
        TravelerState s = new TravelerState();
        try {
            s.phase = Phase.valueOf(t.getString("Phase"));
        } catch (IllegalArgumentException e) {
            s.phase = Phase.TRAVEL;
        }
        s.destination = get(t, "Dest");
        s.origin = get(t, "Origin");
        s.departTarget = get(t, "Depart");
        s.tentSpot = get(t, "TentSpot");
        s.stallSpot = get(t, "StallSpot");
        s.campCenter = get(t, "Camp");
        s.tavern = get(t, "Tavern");
        s.startTick = t.getLong("Start");
        s.phaseTick = t.getLong("PhaseTick");
        s.noTentUntil = t.getLong("NoTentUntil");
        long[] pos = t.getLongArray("TentPos");
        ListTag ids = t.getList("TentBlocks", Tag.TAG_STRING);
        if (pos.length == ids.size()) {      // un guardado a medias se descarta antes que arriesgar quitar bloques ajenos
            for (int i = 0; i < pos.length; i++) {
                s.tentPos.add(pos[i]);
                s.tentBlocks.add(ids.getString(i));
            }
        }
        return s;
    }

    private static void put(CompoundTag t, String key, @Nullable BlockPos p) {
        if (p != null) t.putLong(key, p.asLong());
    }

    @Nullable
    private static BlockPos get(CompoundTag t, String key) {
        return t.contains(key, Tag.TAG_LONG) ? BlockPos.of(t.getLong(key)) : null;
    }
}
