package com.example.wolfwalkers.pack;

/** What a tamed wolf has been told to do (set from its panel). Wild wolves always act on their own. */
public enum WolfMode {
    /** Vanilla behaviour: follows the owner, defends them when they are attacked. */
    FOLLOW,
    /** Sits where it is (vanilla sitting). */
    SIT,
    /** Stays close to the owner and attacks any hostile mob that comes near them. */
    GUARD,
    /** Wanders around its assigned territory, free of the owner. */
    ROAM,
    /** Goes back to its assigned place and stays around it. */
    HOME;

    public static WolfMode byId(int id) {
        WolfMode[] all = values();
        return all[Math.floorMod(id, all.length)];
    }
}
