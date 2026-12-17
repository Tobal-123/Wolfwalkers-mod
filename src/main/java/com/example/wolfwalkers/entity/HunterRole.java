package com.example.wolfwalkers.entity;

import com.example.wolfwalkers.WolfwalkersMod;
import net.minecraft.resources.ResourceLocation;

/**
 * The three kinds of wolf hunter. Everything that tells them apart lives here so the entity and its goals only ask
 * the role (no "if leader" scattered around).
 *
 * <ul>
 *   <li>{@link #SCOUT}: the common one. Walks the woods looking for tracks, falls back when outnumbered.</li>
 *   <li>{@link #TRACKER}: smells a pack from further away, follows a trail for much longer and raises the alarm.</li>
 *   <li>{@link #LEADER}: rare and tough. Sends the party out on expeditions and only fights when it has company.</li>
 * </ul>
 *
 * Ordinals are saved in NBT: only ever append new roles at the end.
 */
public enum HunterRole {
    //      id        hp    armor attack follow sign  skill clue trail  trailTicks courage retreatHp
    SCOUT  ("scout",   22.0D, 0.0D, 1.0D, 26.0D, 20.0D, 1.0D, 1, 4, 1200, 1.0D, 0.50F),
    TRACKER("tracker", 26.0D, 2.0D, 1.5D, 40.0D, 36.0D, 1.6D, 2, 3, 2400, 1.6D, 0.35F),
    LEADER ("leader",  40.0D, 6.0D, 2.0D, 34.0D, 28.0D, 1.2D, 1, 4, 1800, 2.5D, 0.30F);

    public static final int COUNT = values().length;

    private final String id;
    private final double health, armor, attack, followRange, signRange, skill;
    private final int clueGain, trailAt, trailTicks;
    private final double courage;
    private final float retreatHealth;
    private final ResourceLocation texture;

    HunterRole(String id, double health, double armor, double attack, double followRange, double signRange,
               double skill, int clueGain, int trailAt, int trailTicks, double courage, float retreatHealth) {
        this.id = id;
        this.health = health;
        this.armor = armor;
        this.attack = attack;
        this.followRange = followRange;
        this.signRange = signRange;
        this.skill = skill;
        this.clueGain = clueGain;
        this.trailAt = trailAt;
        this.trailTicks = trailTicks;
        this.courage = courage;
        this.retreatHealth = retreatHealth;
        this.texture = new ResourceLocation(WolfwalkersMod.MODID, "textures/entity/hunter/" + id + ".png");
    }

    public String id() { return id; }
    public double health() { return health; }
    public double armor() { return armor; }
    public double attack() { return attack; }
    public double followRange() { return followRange; }
    /** How far (blocks) this hunter can pick up signs of wolves around it. */
    public double signRange() { return signRange; }
    /** Multiplier on the chance of noticing a sign each second. */
    public double skill() { return skill; }
    /** Clues one sign is worth to this hunter. */
    public int clueGain() { return clueGain; }
    /** Clues needed before this hunter starts following a trail. */
    public int trailAt() { return trailAt; }
    /** How long (ticks) a trail stays warm before this hunter gives up. */
    public int trailTicks() { return trailTicks; }
    /** The fight is "even" while prey &lt;= (allies + 1) * courage. Above that the hunter falls back. */
    public double courage() { return courage; }
    /** Health fraction under which the hunter leaves the fight. */
    public float retreatHealth() { return retreatHealth; }
    public ResourceLocation texture() { return texture; }
    public String nameKey() { return "hunter.wolfwalkers.role." + id; }

    public static HunterRole byId(int index) {
        return values()[Math.floorMod(index, COUNT)];
    }
}
