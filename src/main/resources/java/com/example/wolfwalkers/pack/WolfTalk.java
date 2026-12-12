package com.example.wolfwalkers.pack;

import com.example.wolfwalkers.entity.Personalities;
import com.example.wolfwalkers.entity.WolfwalkerNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/** What wolves and villagers say beyond their usual chatter: needs, welcome home, welcome to the village. */
public final class WolfTalk {
    private static final int VARIANTS = 2;

    private WolfTalk() { }

    /** What the wolf needs most right now, or null if it needs nothing. Order = urgency. */
    @Nullable
    public static String need(Wolf wolf) {
        if (WolfNeeds.isWounded(wolf)) return "hurt";
        if (WolfNeeds.thirst(wolf) < WolfNeeds.LOW) return "thirsty";
        if (WolfNeeds.hunger(wolf) < WolfNeeds.LOW) return "hungry";
        if (WolfNeeds.energy(wolf) < 25) return "tired";
        if (WolfNeeds.company(wolf) < WolfNeeds.LOW) return "lonely";
        return null;
    }

    private static Component line(String kind, WolfVoice voice, net.minecraft.util.RandomSource random) {
        return Component.translatable("dialogue.wolfwalkers." + kind + "." + voice.key() + "." + random.nextInt(VARIANTS));
    }

    /** The talk button of the wolf menu: it says what it needs (and where the water is), or its usual chatter. */
    public static void talk(Player player, Wolf wolf) {
        String need = need(wolf);
        if (need == null) {
            Personalities.wolfSays(player, wolf);
            return;
        }
        int pers = Personalities.ofWolf(wolf);
        Component line = line("need." + need, WolfVoice.ofWolf(pers), wolf.getRandom());
        if (need.equals("thirsty")) {
            Component hint = waterHint(player, wolf);
            if (hint != null) line = line.copy().append(hint);
        }
        Personalities.say(player, wolf, wolf.getDisplayName(), line, true, pers, SoundEvents.WOLF_WHINE, 1.0F);
    }

    /** The owner comes home: each bound wolf greets in its own voice. */
    public static void greetOwner(Player owner, Wolf wolf) {
        int pers = Personalities.ofWolf(wolf);
        Personalities.say(owner, wolf, wolf.getDisplayName(), line("greet", WolfVoice.ofWolf(pers), wolf.getRandom()),
                true, pers, wolf.getRandom().nextBoolean() ? SoundEvents.WOLF_PANT : SoundEvents.WOLF_AMBIENT, 1.1F);
    }

    /** A villager welcomes a player in human form. By day it speaks as a person, at night as a wolf. */
    public static void welcomeVisitor(Player player, WolfwalkerNpc npc) {
        boolean wolfForm = npc.isWolfForm();
        int pers = wolfForm ? npc.getWolfPersonality() : npc.getHumanPersonality();
        WolfVoice voice = wolfForm ? WolfVoice.ofWolf(pers) : WolfVoice.ofHuman(pers);
        Component line = line(wolfForm ? "village.wolf" : "village.human", voice, npc.getRandom());
        npc.speak(player, line, wolfForm, pers);
    }

    // ------------------------------------------------------------------ water guide for the player
    @Nullable
    private static Component waterHint(Player player, Wolf wolf) {
        var spot = WaterFinder.find(wolf, 24);
        BlockPos water = spot == null ? null : spot.water();
        if (water == null) return null;
        int dx = water.getX() - wolf.getBlockX(), dz = water.getZ() - wolf.getBlockZ();
        String[] dirs = {"e", "se", "s", "sw", "w", "nw", "n", "ne"};
        int idx = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(dz, dx)) / 45.0D), 8);
        return Component.translatable("dialogue.wolfwalkers.hint.water", (int) Math.sqrt((double) dx * dx + (double) dz * dz),
                Component.translatable("direction.wolfwalkers." + dirs[idx]), water.getX(), water.getY(), water.getZ());
    }
}
