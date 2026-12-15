package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Wolf;
import org.jetbrains.annotations.Nullable;

/**
 * Name-tag Easter eggs (client side only: they change how an animal is DRAWN, nothing about the animal itself):
 *  - a cat called "Argos" wears the Argos skin and its name is shown in gold;
 *  - a wolf called "Link" wears the blue-eyed wolf skin (Twilight Princess);
 *  - a wolf called "Loona" wears Loona's skin (Helluva Boss).
 * The name is compared ignoring case and surrounding spaces. Wolves are every {@link Wolf}: vanilla, Wild Wolf and Spirit Wolf.
 * The skin stays wherever the animal is (any biome, any dimension) for as long as it keeps that name.
 */
public final class EasterEggs {
    private static final ResourceLocation ARGOS = tex("argos_cat");
    private static final ResourceLocation LINK = tex("link_wolf");
    private static final ResourceLocation LOONA = tex("loona_wolf");

    private EasterEggs() { }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(WolfwalkersMod.MODID, "textures/entity/easter/" + name + ".png");
    }

    private static boolean named(Entity entity, String name) {
        return entity.hasCustomName() && entity.getCustomName().getString().trim().equalsIgnoreCase(name);
    }

    public static boolean isArgos(Entity entity) {
        return entity instanceof Cat && named(entity, "Argos");
    }

    @Nullable
    public static ResourceLocation catSkin(Cat cat) {
        return isArgos(cat) ? ARGOS : null;
    }

    /** The Easter egg skin of this wolf, or null when it has none (wrong name). */
    @Nullable
    public static ResourceLocation wolfSkin(Wolf wolf) {
        if (!wolf.hasCustomName()) return null;
        if (named(wolf, "Link")) return LINK;
        if (named(wolf, "Loona")) return LOONA;
        return null;
    }
}
