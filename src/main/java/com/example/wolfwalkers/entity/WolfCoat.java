package com.example.wolfwalkers.entity;

import com.example.wolfwalkers.WolfwalkersMod;
import net.minecraft.resources.ResourceLocation;

/** The fur variants. Gold is reserved for the Spirit Wolf, so it is not here. */
public enum WolfCoat {
    ASH("ash"), TIMBER("timber"), SNOWY("snowy"), BLACK("black"),
    RUSSET("russet"), SPOTTED("spotted"), STRIPED("striped"),
    // the nine 1.20.5 variants, for the player's wolf form. Appended so saved coats keep their numbers.
    VANILLA_PALE("vanilla_pale"), VANILLA_WOODS("vanilla_woods"), VANILLA_ASHEN("vanilla_ashen"),
    VANILLA_BLACK("vanilla_black"), VANILLA_CHESTNUT("vanilla_chestnut"), VANILLA_RUSTY("vanilla_rusty"),
    VANILLA_SPOTTED("vanilla_spotted"), VANILLA_STRIPED("vanilla_striped"), VANILLA_SNOWY("vanilla_snowy");

    public static final int COUNT = values().length;
    /** Coats a player may pick in the customization screen: all of them (gold is not in this list). */
    public static final int CUSTOM_COUNT = COUNT;

    private final String id;
    private final ResourceLocation texture;

    WolfCoat(String id) {
        this.id = id;
        this.texture = id.equals("vanilla_pale")
                ? new ResourceLocation("textures/entity/wolf/wolf.png")     // PALE is the game's own wolf
                : new ResourceLocation(WolfwalkersMod.MODID,
                        "textures/entity/wolf/" + id.replace("vanilla_", "vanilla/") + ".png");
    }

    public String id() { return id; }
    public ResourceLocation texture() { return texture; }

    public static WolfCoat byId(int index) {
        return values()[Math.floorMod(index, COUNT)];
    }
}
