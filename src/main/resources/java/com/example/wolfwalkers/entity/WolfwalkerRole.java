package com.example.wolfwalkers.entity;

import com.example.wolfwalkers.WolfwalkersMod;
import net.minecraft.resources.ResourceLocation;

/** The seven kinds of wild villager. Each has a human skin and a wolf form (coat + eye colour). */
public enum WolfwalkerRole {
    FORAGER("forager", WolfCoat.TIMBER, 3),
    SHAMAN("shaman", WolfCoat.SNOWY, 5),
    HUNTER("hunter", WolfCoat.RUSSET, 2),
    WOODSMAN("woodsman", WolfCoat.BLACK, 0),
    SHEPHERD("shepherd", WolfCoat.SPOTTED, 1),
    HERMIT("hermit", WolfCoat.ASH, 6),
    BAKER("baker", WolfCoat.STRIPED, 2);   // appended last so saved roles keep their numbers

    public static final int COUNT = values().length;

    private final String id;
    private final WolfCoat coat;
    private final int eyes;
    private final ResourceLocation texture;

    WolfwalkerRole(String id, WolfCoat coat, int eyes) {
        this.id = id;
        this.coat = coat;
        this.eyes = eyes;
        this.texture = new ResourceLocation(WolfwalkersMod.MODID, "textures/entity/wolfwalker/" + id + ".png");
    }

    public String id() { return id; }
    public WolfCoat coat() { return coat; }
    public int eyes() { return eyes; }
    public ResourceLocation texture() { return texture; }

    public static WolfwalkerRole byId(int index) {
        return values()[Math.floorMod(index, COUNT)];
    }
}
