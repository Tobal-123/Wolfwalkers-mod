package com.example.wolfwalkers.christmas;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;

/** Por dónde va la función de cada aldea (para no repetirla el mismo día, ni tras reiniciar). */
final class PlayLog extends SavedData {
    CompoundTag tag = new CompoundTag();

    static PlayLog load(CompoundTag saved) {
        PlayLog log = new PlayLog();
        log.tag = saved.getCompound("Plays").copy();
        return log;
    }

    @Override
    public CompoundTag save(CompoundTag out) {
        out.put("Plays", tag);
        return out;
    }
}
