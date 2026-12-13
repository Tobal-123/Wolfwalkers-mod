package com.example.wolfwalkers.entity;

import com.example.wolfwalkers.util.Lang;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Personalities. Wolves (wild wolves, spirit wolves, and wolfwalker villagers in wolf form) draw from the
 * 30 wolf personalities. People (wolfwalker villagers in human form) draw from the 40 human personalities.
 * A wolfwalker villager has one of each and alternates between them as it changes form.
 *
 * Each personality has 8 lines in the language files:
 *   dialogue.wolfwalkers.pers.<h|w>.<id>.0..5   what it says to anybody
 *   dialogue.wolfwalkers.pers.<h|w>.<id>.6..7   what it says to a player in wolf form (kin)
 */
public final class Personalities {
    public static final String[] WOLF = {
            "adventurous", "rebellious", "protective", "maternal", "brave", "shy", "distrustful", "playful",
            "mischievous", "wise", "observant", "territorial", "dominant", "lazy", "affectionate", "solitary",
            "curious", "loyal", "cowardly", "pacifist", "aggressive", "competitive", "joker", "melancholic",
            "independent", "sociable", "jealous", "cunning", "impulsive", "calm"
    };

    public static final String[] HUMAN = {
            "curious", "explorer", "hardworking", "responsible", "authoritarian", "intimidating", "kind", "hospitable",
            "merchant", "opportunist", "fearful", "superstitious", "skeptic", "rational", "rebel", "questioner",
            "ambitious", "manipulative", "wise", "melancholic", "joker", "jealous", "benevolent", "selfish",
            "coward", "brave", "loyal", "traitor", "solitary", "sociable", "pacifist", "conflictive",
            "healer", "protector", "adventurer", "distrustful", "optimist", "pessimist", "proud", "humble"
    };

    private Personalities() { }

    public static int randomWolf(RandomSource random) { return random.nextInt(WOLF.length); }

    public static int randomHuman(RandomSource random) { return random.nextInt(HUMAN.length); }

    /** Vanilla wolves cannot store extra data, so their personality comes from their UUID: always the same wolf, same mood. */
    public static int ofWolf(Entity wolf) {
        UUID id = wolf.getUUID();
        long mixed = id.getMostSignificantBits() * 31L + id.getLeastSignificantBits();
        return Math.floorMod(Long.hashCode(mixed ^ (mixed >>> 17)), WOLF.length);
    }

    public static Component name(boolean wolf, int index) {
        String[] ids = wolf ? WOLF : HUMAN;
        return Lang.tr("personality.wolfwalkers." + (wolf ? "wolf." : "human.")
                + ids[Math.floorMod(index, ids.length)]);
    }

    public static final int GENERAL_LINES = 6;   // keys .0 to .5
    public static final int KIN_LINES = 2;       // keys .6 and .7

    /** The last line each speaker used, so the same one is never said twice in a row. Server thread only. */
    private static final Map<UUID, Integer> LAST = new LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, Integer> eldest) {
            return size() > 256;
        }
    };

    /**
     * Picks a personality that nobody close by already has, so a village (or a pack) does not repeat itself.
     * If every personality is taken it falls back to a plain random one.
     */
    public static int pickUnused(boolean wolf, Set<Integer> used, RandomSource random) {
        int count = (wolf ? WOLF : HUMAN).length;
        for (int tries = 0; tries < 24; tries++) {
            int candidate = random.nextInt(count);
            if (!used.contains(candidate)) return candidate;
        }
        return random.nextInt(count);
    }

    /** One line in this personality's voice. A player in wolf form is "kin" and hears the kin lines most of the time. */
    public static Component line(boolean wolfSpeaker, int index, boolean kin, RandomSource random) {
        return line(null, wolfSpeaker, index, kin, random);
    }

    /** Same, but remembers what {@code speaker} said last and avoids repeating it. */
    public static Component line(@Nullable UUID speaker, boolean wolfSpeaker, int index, boolean kin, RandomSource random) {
        String[] ids = wolfSpeaker ? WOLF : HUMAN;
        String id = ids[Math.floorMod(index, ids.length)];
        boolean useKin = kin && random.nextInt(5) < 3;
        int last = speaker == null ? -1 : LAST.getOrDefault(speaker, -1);
        int k = last;
        for (int tries = 0; tries < 6 && k == last; tries++) {
            k = useKin ? GENERAL_LINES + random.nextInt(KIN_LINES) : random.nextInt(GENERAL_LINES);
        }
        if (speaker != null) LAST.put(speaker, k);
        return Lang.tr("dialogue.wolfwalkers.pers." + (wolfSpeaker ? "w." : "h.") + id + "." + k);
    }

    /** Any wolf (vanilla, wild, spirit) says something in its own personality. A wolf-form player always counts as kin. */
    public static void wolfSays(Player player, Wolf wolf) {
        int personality = ofWolf(wolf);
        boolean kin = com.example.wolfwalkers.registry.ModEffects.isWolf(player);
        say(player, wolf, wolf.getDisplayName(), line(wolf.getUUID(), true, personality, kin, wolf.getRandom()),
                true, personality, SoundEvents.WOLF_AMBIENT, 1.0F);
    }

    /** Sends "<Name (Personality)> line" to the player and plays the speaker's voice. */
    public static void say(Player player, Entity speaker, Component speakerName, Component line,
                           boolean wolfSpeaker, int personality, SoundEvent sound, float pitch) {
        Component header = Component.literal("<").append(speakerName).append(" (")
                .append(name(wolfSpeaker, personality)).append(")> ");
        player.sendSystemMessage(header.copy().append(line));
        if (sound != null) {
            speaker.playSound(sound, 1.0F, pitch);
        }
    }
}
