package com.example.wolfwalkers.village;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Set;

/** Aldeas subterráneas que ya tienen su escalera a la superficie (se excava una sola vez). */
final class CaveVillageData extends SavedData {
    private static final String NAME = "wolfwalkers_cave_stairs";

    final Set<Long> done = new HashSet<>();

    static CaveVillageData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(CaveVillageData::load, CaveVillageData::new, NAME);
    }

    private static CaveVillageData load(CompoundTag tag) {
        CaveVillageData data = new CaveVillageData();
        for (long key : tag.getLongArray("Done")) data.done.add(key);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLongArray("Done", done.stream().mapToLong(Long::longValue).toArray());
        return tag;
    }
}
