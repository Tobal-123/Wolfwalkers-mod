package com.example.wolfwalkers.christmas;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/** Las aldeas ya adornadas (cada una se adorna una sola vez). */
public final class ChristmasVillages extends SavedData {
    private static final String NAME = "wolfwalkers_christmas";

    /** Punto de reunión de la aldea -> posición de su hogar (la hoguera del mercado). */
    final Map<Long, Long> villages = new HashMap<>();

    static ChristmasVillages get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(ChristmasVillages::load, ChristmasVillages::new, NAME);
    }

    private static ChristmasVillages load(CompoundTag tag) {
        ChristmasVillages data = new ChristmasVillages();
        CompoundTag saved = tag.getCompound("Hearths");
        for (String key : saved.getAllKeys()) data.villages.put(Long.parseLong(key), saved.getLong(key));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag saved = new CompoundTag();
        villages.forEach((center, hearth) -> saved.putLong(Long.toString(center), hearth));
        tag.put("Hearths", saved);
        return tag;
    }
}
