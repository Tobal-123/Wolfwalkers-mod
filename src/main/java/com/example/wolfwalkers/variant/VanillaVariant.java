package com.example.wolfwalkers.variant;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/** The nine wolf variants of Minecraft 1.20.5, brought to 1.20.1. Each belongs to one biome; PALE is the default. */
public enum VanillaVariant {
    PALE("pale", Biomes.TAIGA),
    WOODS("woods", Biomes.FOREST),
    ASHEN("ashen", Biomes.SNOWY_TAIGA),
    BLACK("black", Biomes.OLD_GROWTH_PINE_TAIGA),
    CHESTNUT("chestnut", Biomes.OLD_GROWTH_SPRUCE_TAIGA),
    RUSTY("rusty", Biomes.SPARSE_JUNGLE),
    SPOTTED("spotted", Biomes.SAVANNA_PLATEAU),
    STRIPED("striped", Biomes.WOODED_BADLANDS),
    SNOWY("snowy", Biomes.GROVE);

    private final String id;
    private final ResourceKey<Biome> biome;

    VanillaVariant(String id, ResourceKey<Biome> biome) {
        this.id = id;
        this.biome = biome;
    }

    public String id() { return id; }

    public static VanillaVariant byId(String id) {
        for (VanillaVariant v : values()) {
            if (v.id.equals(id)) return v;
        }
        return PALE;
    }

    public static VanillaVariant forBiome(Holder<Biome> holder) {
        for (VanillaVariant v : values()) {
            if (holder.is(v.biome)) return v;
        }
        return PALE;
    }
}
