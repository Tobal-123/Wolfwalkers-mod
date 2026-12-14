package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.item.WolfArmorTier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.Set;

/**
 * Armor trims on wolf armor. The trim itself is vanilla's: smithing table + armor trim template + material, stored in the
 * item's "Trim" tag (the wolf armors are in the minecraft:trimmable_armor item tag, so the vanilla smithing recipes accept them).
 * Only the drawing is ours: the 16 pattern textures are white masks in the wolf's UV layout and get tinted with the material.
 */
public final class WolfTrims {
    private WolfTrims() { }

    private static final Set<String> PATTERNS = Set.of("sentry", "dune", "coast", "wild", "ward", "eye", "vex", "tide",
            "snout", "rib", "spire", "wayfinder", "shaper", "silence", "raiser", "host");

    /** Vanilla trim material colours (the ones of the tooltip text). */
    private static final Map<String, Integer> COLORS = Map.ofEntries(
            Map.entry("quartz", 0xE3D4C4), Map.entry("iron", 0xECECEC), Map.entry("netherite", 0x625859),
            Map.entry("redstone", 0x971607), Map.entry("copper", 0xB4684D), Map.entry("gold", 0xDEB12D),
            Map.entry("emerald", 0x11A036), Map.entry("diamond", 0x6EECD2), Map.entry("lapis", 0x416E97),
            Map.entry("amethyst", 0x9A5CC6));
    /** Like vanilla, a trim of the same material as the armor is drawn darker so it stays visible. */
    private static final Map<String, Integer> DARKER = Map.of(
            "iron", 0x919191, "netherite", 0x3B2E2F, "gold", 0xA97F1E, "diamond", 0x37867C, "copper", 0x8A4A36);

    /** Texture of a pattern; patterns from other mods fall back to one of ours, always the same one for the same name. */
    public static ResourceLocation texture(ResourceLocation pattern) {
        String name = pattern.getPath();
        if (!PATTERNS.contains(name)) {
            Object[] all = PATTERNS.stream().sorted().toArray();
            name = (String) all[Math.floorMod(pattern.toString().hashCode(), all.length)];
        }
        return new ResourceLocation(WolfwalkersMod.MODID, "textures/entity/wolf_armor/trims/" + name + ".png");
    }

    /** RGB colour of a material's trim on a given armor tier (materials from other mods get a neutral grey). */
    public static int color(String material, WolfArmorTier tier) {
        if (tier != null && material.equals(tier.id()) && DARKER.containsKey(material)) return DARKER.get(material);
        return COLORS.getOrDefault(material, 0xB8B8B8);
    }

    /** For inventory icons: the colour from the stack's "Trim" tag, or -1 (white) when it has none. */
    public static int iconColor(ItemStack stack, WolfArmorTier tier) {
        CompoundTag trim = stack.getTagElement("Trim");
        if (trim == null || !trim.contains("material")) return -1;
        String id = trim.getString("material");
        return color(id.substring(id.indexOf(':') + 1), tier) | 0xFF000000;
    }

    public static boolean hasTrim(ItemStack stack) {
        CompoundTag trim = stack.getTagElement("Trim");
        return trim != null && trim.contains("material") && trim.contains("pattern");
    }
}
