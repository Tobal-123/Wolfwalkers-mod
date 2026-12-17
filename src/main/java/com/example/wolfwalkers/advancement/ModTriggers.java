package com.example.wolfwalkers.advancement;

import net.minecraft.advancements.CriteriaTriggers;

/** The criteria the mod's advancements listen to (see data/wolfwalkers/advancements). Registered once in common setup. */
public final class ModTriggers {
    /** A player killed a Wolfwalker villager. */
    public static final WwTrigger KILLED_WOLFWALKER = new WwTrigger("killed_wolfwalker");
    /** A player took part in beating a (non-angry) villager raid on a wolfwalker village. */
    public static final WwTrigger DEFENDED_VILLAGE = new WwTrigger("defended_village");
    /** A village despises the player (red bar full, Evil Eye applied). */
    public static final WwTrigger HATED_VILLAGE = new WwTrigger("hated_village");
    /** A player crafted a mod item (condition "item"). */
    public static final WwTrigger CRAFTED = new WwTrigger("crafted");
    /** The Pack Staff guided 1 to 3 wolves and one of them reached the water / food. */
    public static final WwTrigger GUIDED_PACK = new WwTrigger("guided_pack");
    /** The totem ritual (3x3 water pool, stone brick in the centre, totem on top) is built. */
    public static final WwTrigger TOTEM_RITUAL = new WwTrigger("totem_ritual");

    private static boolean registered;

    private ModTriggers() { }

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        CriteriaTriggers.register(KILLED_WOLFWALKER);
        CriteriaTriggers.register(DEFENDED_VILLAGE);
        CriteriaTriggers.register(HATED_VILLAGE);
        CriteriaTriggers.register(CRAFTED);
        CriteriaTriggers.register(GUIDED_PACK);
        CriteriaTriggers.register(TOTEM_RITUAL);
    }
}
