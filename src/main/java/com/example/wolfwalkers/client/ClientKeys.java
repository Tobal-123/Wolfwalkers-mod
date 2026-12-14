package com.example.wolfwalkers.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

public class ClientKeys {
    public static final KeyMapping CUSTOMIZE = new KeyMapping(
            "key.wolfwalkers.customize", InputConstants.KEY_K, "key.categories.wolfwalkers");

    /** Opens the list of errands. The key next to L on a Spanish keyboard (ñ) is GLFW's "semicolon": same physical key. */
    public static final KeyMapping QUESTS = new KeyMapping(
            "key.wolfwalkers.quests", InputConstants.KEY_SEMICOLON, "key.categories.wolfwalkers");
}
