package com.example.wolfwalkers.util;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Translatable text for everything the SERVER sends to a player (villager and wolf dialogue, messages).
 *
 * The server only sends the key ("opinion.wolfwalkers.line.3.2"); the client looks the text up in its language files. If the
 * client does not have this mod's language files (the mod is only on the server, a resource pack replaced them, a
 * language the client has not loaded...) the player used to read the raw key in the chat. Now every message also carries
 * the English text as a fallback, so a line is always readable: the client's own language wins when it has the key, and
 * English is shown when it does not.
 */
public final class Lang {
    private static Map<String, String> english;

    private Lang() { }

    private static synchronized Map<String, String> english() {
        if (english == null) {
            Map<String, String> map = new HashMap<>();
            try (InputStream in = Lang.class.getResourceAsStream("/assets/wolfwalkers/lang/en_us.json")) {
                if (in != null) {
                    JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                    json.entrySet().forEach(e -> map.put(e.getKey(), e.getValue().getAsString()));
                }
            } catch (Exception ignored) {
                // no fallback available: plain translatable components, as before
            }
            english = map;
        }
        return english;
    }

    public static MutableComponent tr(String key, Object... args) {
        String fallback = english().get(key);
        return fallback == null ? Component.translatable(key, args) : Component.translatableWithFallback(key, fallback, args);
    }
}
