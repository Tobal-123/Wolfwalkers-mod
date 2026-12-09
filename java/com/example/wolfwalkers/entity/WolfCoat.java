package com.example.wolfwalkers.entity;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.util.Season;
import net.minecraft.resources.ResourceLocation;

/** The fur variants. Gold is reserved for the Spirit Wolf, so it is not here. */
public enum WolfCoat {
    ASH("ash"), TIMBER("timber"), SNOWY("snowy"), BLACK("black"),
    RUSSET("russet"), SPOTTED("spotted"), STRIPED("striped");

    public static final int COUNT = values().length;
    /** Coats a player may pick in the customization screen: everything except GOLDEN (exclusive to the Spirit Wolf). */
    public static final int CUSTOM_COUNT = COUNT - 1;

    private final String id;
    private final ResourceLocation texture;
    private final ResourceLocation festiveTexture;

    WolfCoat(String id) {
        this.id = id;
        this.texture = new ResourceLocation(WolfwalkersMod.MODID,
                id.equals("golden") ? "textures/entity/spirit_wolf.png" : "textures/entity/wolf/" + id + ".png");
        this.festiveTexture = new ResourceLocation(WolfwalkersMod.MODID, "textures/entity/wolf/festive/" + id + ".png");
    }

    public String id() { return id; }
    /** The coat; in December it wears a red-and-white scarf. */
    public ResourceLocation texture() { return Season.isChristmas() ? festiveTexture : texture; }

    public static WolfCoat byId(int index) {
        return values()[Math.floorMod(index, COUNT)];
    }
}
