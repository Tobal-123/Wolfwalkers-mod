package com.example.wolfwalkers.totem;

/** The five powers of the Pack Totem. Level n needs the pack to reach the wolves shown (1-4, 5-8, 9-12, 13-16, 17-20). */
public enum TotemPower {
    REGENERATION(1, 1, false),   // I:   basic regeneration (automatic)
    RECOVERY(2, 5, false),       // II:  greater recovery: Regeneration II, and the pack's wolves heal (automatic)
    PROTECTION(3, 9, true),      // III: protection of the pack: Resistance for players and wolves (claim)
    ADVANCED(4, 13, true),       // IV:  advanced recovery: Regeneration III and calling back fallen wolves (claim)
    MAX(5, 17, true);            // V:   maximum power: Regeneration IV, wider aura, faster calling back (claim)

    public final int level;
    public final int wolvesNeeded;
    public final boolean needsClaim;

    TotemPower(int level, int wolvesNeeded, boolean needsClaim) {
        this.level = level;
        this.wolvesNeeded = wolvesNeeded;
        this.needsClaim = needsClaim;
    }

    public String key() { return name().toLowerCase(); }
}
