package com.example.wolfwalkers.entity;

/** Glowing eye colours. Index 0 = natural (the eyes painted on the coat texture). */
public final class WolfEyes {
    public static final String[] IDS = {"natural", "ice", "amber", "green", "red", "violet", "white"};
    public static final int COUNT = IDS.length;
    private static final float[][] RGB = {
            {1F, 1F, 1F}, {0.40F, 0.85F, 1F}, {1F, 0.70F, 0.15F}, {0.35F, 1F, 0.45F},
            {1F, 0.20F, 0.20F}, {0.75F, 0.45F, 1F}, {1F, 1F, 1F}};

    private WolfEyes() {}

    public static float[] rgb(int index) {
        return RGB[Math.floorMod(index, COUNT)];
    }
}
