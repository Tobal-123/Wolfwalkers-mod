package com.example.wolfwalkers.pack;

import com.example.wolfwalkers.entity.Personalities;

import java.util.HashMap;
import java.util.Map;

/**
 * The 30 wolf and 40 human personalities fall into six "voices". The new lines (needs, greetings, welcomes) are
 * written once per voice and personality picks the voice, so each one still sounds like itself.
 */
public enum WolfVoice {
    PROUD, WARM, LAZY, WILD, JOKER, QUIET;

    public String key() { return name().toLowerCase(); }

    private static final Map<String, WolfVoice> WOLF = new HashMap<>();
    private static final Map<String, WolfVoice> HUMAN = new HashMap<>();

    private static void put(Map<String, WolfVoice> m, WolfVoice v, String... ids) {
        for (String id : ids) m.put(id, v);
    }

    static {
        put(WOLF, PROUD, "brave", "dominant", "aggressive", "competitive", "territorial", "protective", "rebellious");
        put(WOLF, WARM, "maternal", "affectionate", "loyal", "sociable", "pacifist");
        put(WOLF, LAZY, "lazy", "calm", "melancholic");
        put(WOLF, WILD, "adventurous", "curious", "impulsive", "independent", "solitary");
        put(WOLF, JOKER, "playful", "joker", "mischievous", "cunning");
        put(WOLF, QUIET, "shy", "distrustful", "observant", "wise", "cowardly", "jealous");

        put(HUMAN, PROUD, "authoritarian", "intimidating", "ambitious", "brave", "proud", "protector", "conflictive", "rebel");
        put(HUMAN, WARM, "kind", "hospitable", "benevolent", "loyal", "sociable", "healer", "pacifist", "humble", "optimist");
        put(HUMAN, WILD, "curious", "explorer", "adventurer", "solitary", "questioner");
        put(HUMAN, JOKER, "joker", "merchant", "manipulative", "traitor", "opportunist");
        put(HUMAN, LAZY, "melancholic", "pessimist", "selfish");
        put(HUMAN, QUIET, "fearful", "superstitious", "skeptic", "rational", "coward", "jealous", "distrustful", "wise",
                "responsible", "hardworking");
    }

    public static WolfVoice ofWolf(int personality) {
        return WOLF.getOrDefault(Personalities.WOLF[Math.floorMod(personality, Personalities.WOLF.length)], QUIET);
    }

    public static WolfVoice ofHuman(int personality) {
        return HUMAN.getOrDefault(Personalities.HUMAN[Math.floorMod(personality, Personalities.HUMAN.length)], QUIET);
    }
}
