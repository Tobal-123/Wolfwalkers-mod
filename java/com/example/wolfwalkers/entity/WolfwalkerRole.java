package com.example.wolfwalkers.entity;

import com.example.wolfwalkers.WolfwalkersMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

/** The eight kinds of wild villager (seven civilians and the guard). Each has a human skin and a wolf form (coat + eye colour). */
public enum WolfwalkerRole {
    FORAGER("forager", WolfCoat.TIMBER, 3),
    SHAMAN("shaman", WolfCoat.SNOWY, 5),
    HUNTER("hunter", WolfCoat.RUSSET, 2),
    WOODSMAN("woodsman", WolfCoat.BLACK, 0),
    SHEPHERD("shepherd", WolfCoat.SPOTTED, 1),
    HERMIT("hermit", WolfCoat.ASH, 6),
    BAKER("baker", WolfCoat.STRIPED, 2),   // appended so saved roles keep their numbers
    GUARD("guard", WolfCoat.BLACK, 4);     // always last: random villagers never roll it (see randomCivilian)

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

    /** A random civilian job: the guard is never rolled by chance, only placed on purpose (village keeper, spawn egg). */
    public static WolfwalkerRole randomCivilian(RandomSource random) {
        return values()[random.nextInt(COUNT - 1)];
    }

    public static WolfwalkerRole byId(int index) {
        return values()[Math.floorMod(index, COUNT)];
    }
}
