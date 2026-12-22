package com.example.wolfwalkers.village;

import net.minecraft.world.entity.npc.AbstractVillager;
import com.example.wolfwalkers.util.Lang;
import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.WolfwalkerNpc;
import com.example.wolfwalkers.registry.ModEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * What the people of vanilla villages think of wolfwalkers (wolf-form players and wolfwalker villagers).
 *
 * Opinions are divided, like in Kilkenny: every villager has its own, from -2 (hostile) to +2 (devoted), taken from its
 * UUID the first time and saved with it. A village also has two preachers, one that spreads hatred and one that
 * preaches love and compassion (the village keeper picks them). Both talk to whoever is near and nudge their neighbours'
 * opinions, so a village can slowly lean one way or the other.
 *
 *   -2 hostile : yells, refuses to trade with a wolf-form player, calls the iron golems
 *   -1 wary    : runs away from wolf-form players, charges more
 *    0 doubtful: just talks
 *   +1 friendly: kind words, small discount
 *   +2 devoted : kind words, bigger discount
 *
 * Everything runs on the server, once every two seconds per player, and only when a wolf-form player (or a preacher) is near.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class VillagerOpinions {
    public enum Preacher { NONE, HATE, LOVE, DUAL }

    public static final int MIN = -2;
    public static final int MAX = 2;
    private static final String OPINION = "WwOpinion";
    private static final String PREACHER = "WwPreacher";
    private static final String SPOKE = "WwSpoke";
    private static final String NUDGED = "WwNudged";
    private static final String INCITED = "WwIncited";
    private static final String HEARD = "WwHeardOpinion";
    /** On an iron golem: the player this mod sent it after (a golem that is angry for vanilla reasons never carries it). */
    private static final String ALERTED = "WwAlerted";
    /** On an iron golem: the wolfwalker villager (in wolf form) this mod sent it after. */
    private static final String ALERTED_NPC = "WwAlertedNpc";
    /** On a villager: when it last pointed a wolf-form wolfwalker villager out to the golems. */
    private static final String ACCUSED = "WwAccusedNpc";
    /** Name keys of the nativity figures (Mary, Joseph, the Child), see generate_structures.py. */
    private static final String SCENERY_NAME = "nativity.wolfwalkers.";

    private static final int[] LINE_COUNT = {6, 6, 6, 6, 6};     // per opinion -2..+2
    private static final int REFUSE_LINES = 4;
    private static final int HATE_LINES = 8, HATE_AT_WOLF = 4, LOVE_LINES = 8, LOVE_AT_WOLF = 4;
    /** Lines of the preacher of both paths (his own words, see preach). */
    private static final int DUAL_LINES = 6;

    private VillagerOpinions() { }

    // ---------------------------------------------------------------- scenery
    /**
     * Mary, Joseph and the Child of the nativity scene are villagers only in body: they are scenery. They are frozen
     * (NoAI) and silent, and they must not have an opinion, talk, preach, accuse anyone, refuse to trade or count as
     * inhabitants of the village. Anything frozen counts as scenery, too (a villager with no AI cannot take part in
     * village life anyway).
     */
    public static boolean isDecoration(Villager villager) {
        if (villager.isNoAi() || WolfwalkerRaid.isRaider(villager)) return true;   // raiders have a single purpose
        Component name = villager.getCustomName();
        return name != null && name.getContents() instanceof TranslatableContents key
                && key.getKey().startsWith(SCENERY_NAME);
    }

    /** A villager that can speak: alive, adult, awake, not scenery, not in the middle of a trade. */
    private static boolean canTalk(Villager villager) {
        return villager.isAlive() && !villager.isBaby() && !villager.isSleeping() && !villager.isTrading()
                && !isDecoration(villager);
    }

    /** Wolfwalkers are never scenery; a frozen one cannot take part, though. */
    public static boolean isDecoration(AbstractVillager person) {
        return person instanceof Villager villager ? isDecoration(villager) : person.isNoAi();
    }

    /** Decoration nobody can deal with. Tavern residents stand still but are not scenery. */
    public static boolean isScenery(AbstractVillager person) {
        return isDecoration(person) && !com.example.wolfwalkers.tavern.TavernResidents.isResident(person);
    }

    // ---------------------------------------------------------------- data
    /** A wolfwalker villager is friendly to wolves and never changes: what it thinks of YOU is your standing. */
    public static int opinionOf(AbstractVillager person) {
        return person instanceof Villager villager ? opinionOf(villager) : 1;
    }

    public static int opinionOf(Villager villager) {
        CompoundTag data = villager.getPersistentData();
        if (!data.contains(OPINION)) {
            data.putInt(OPINION, initialOpinion(villager.getUUID()));
        }
        return data.getInt(OPINION);
    }

    public static void setOpinion(Villager villager, int opinion) {
        villager.getPersistentData().putInt(OPINION, Math.max(MIN, Math.min(MAX, opinion)));
    }

    /** 15% hostile, 25% wary, 20% doubtful, 25% friendly, 15% devoted: divided, as the story says. */
    private static int initialOpinion(UUID id) {
        long mixed = id.getMostSignificantBits() * 31L + id.getLeastSignificantBits();
        int roll = Math.floorMod(Long.hashCode(mixed ^ (mixed >>> 23)), 100);
        if (roll < 15) return -2;
        if (roll < 40) return -1;
        if (roll < 60) return 0;
        if (roll < 85) return 1;
        return 2;
    }

    public static Preacher preacherOf(Villager villager) {
        int value = villager.getPersistentData().getInt(PREACHER);
        return value == 1 ? Preacher.HATE : value == 2 ? Preacher.LOVE : value == 3 ? Preacher.DUAL : Preacher.NONE;
    }

    /** Makes this villager a preacher: a name over its head, and a heart that never changes. */
    public static void makePreacher(Villager villager, Preacher type) {
        villager.getPersistentData().putInt(PREACHER, type == Preacher.HATE ? 1 : type == Preacher.LOVE ? 2 : type == Preacher.DUAL ? 3 : 0);
        if (type == Preacher.NONE) return;
        setOpinion(villager, type == Preacher.HATE ? MIN : type == Preacher.LOVE ? MAX : 0);
        villager.setCustomName(Lang.tr(type == Preacher.HATE ? "entity.wolfwalkers.preacher_hate"
                        : type == Preacher.LOVE ? "entity.wolfwalkers.preacher_love" : "entity.wolfwalkers.preacher_dual")
                .withStyle(type == Preacher.HATE ? ChatFormatting.DARK_RED
                        : type == Preacher.LOVE ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GOLD));
        villager.setCustomNameVisible(true);
    }

    private static boolean isWolfwalker(net.minecraft.world.entity.LivingEntity entity) {
        return (entity instanceof Player player && ModEffects.isWolf(player))
                || (entity instanceof WolfwalkerNpc npc && npc.isWolfForm());
    }

    // ---------------------------------------------------------------- behaviour of the villager itself
    /** Wary and hostile villagers keep their distance from wolfwalkers. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof Villager villager)) return;
        if (isDecoration(villager)) return;
        villager.goalSelector.addGoal(1, new AvoidEntityGoal<>(villager, Player.class, 9.0F, 0.55D, 0.75D,
                e -> e instanceof Player p && ModEffects.isWolf(p) && opinionOf(villager) <= -1));
        villager.goalSelector.addGoal(1, new AvoidEntityGoal<>(villager, WolfwalkerNpc.class, 7.0F, 0.55D, 0.7D,
                e -> e instanceof WolfwalkerNpc n && n.isWolfForm() && opinionOf(villager) <= -1));
    }

    /**
     * Villagers think with a Brain (walk targets, activities), and every few ticks it replaces whatever path an
     * AvoidEntityGoal started, so the goals above alone often did nothing: wary and hostile villagers kept walking
     * up to wolfwalkers. Once a second this also gives the Brain its own walk target away from the nearest wolfwalker
     * (a wolf-form player or a wolfwalker villager in wolf form), which is what the Brain actually obeys.
     *
     * Hostile villagers (and the preacher of hate) also point a wolfwalker VILLAGER out to the iron golems, but only
     * once it has turned into a wolf (at night, or when it is threatened): in human form nobody knows what it is.
     */
    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Villager villager) {
            villagerTick(villager);
        } else if (entity instanceof IronGolem golem) {
            golemTick(golem);
        }
    }

    private static void villagerTick(Villager villager) {
        if (!(villager.level() instanceof ServerLevel level)) return;
        if ((villager.tickCount + villager.getId()) % 20 != 0) return;
        if (!villager.isAlive() || villager.isSleeping() || villager.isTrading() || isDecoration(villager)) return;
        int opinion = opinionOf(villager);
        if (opinion > -1) return;

        LivingEntity threat = null;
        double best = 9.0D * 9.0D;
        for (Player player : level.players()) {
            if (player.isSpectator() || player.isCreative() || !ModEffects.isWolf(player)) continue;
            double distance = player.distanceToSqr(villager);
            if (distance < best) {
                best = distance;
                threat = player;
            }
        }
        WolfwalkerNpc seen = null;
        double seenDistance = 12.0D * 12.0D;
        AABB area = villager.getBoundingBox().inflate(12.0D, 4.0D, 12.0D);
        for (WolfwalkerNpc npc : level.getEntitiesOfClass(WolfwalkerNpc.class, area, n -> n.isAlive() && n.isWolfForm())) {
            double distance = npc.distanceToSqr(villager);
            if (distance < best) {
                best = distance;
                threat = npc;
            }
            if (distance < seenDistance && villager.hasLineOfSight(npc)) {
                seenDistance = distance;
                seen = npc;
            }
        }
        if (opinion <= MIN && seen != null) accuseNpc(level, villager, seen);
        if (threat == null) return;
        Vec3 away = DefaultRandomPos.getPosAway(villager, 12, 5, threat.position());
        if (away != null) {
            villager.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(away, 0.65F, 1));
        }
    }

    /** A hostile villager sees a wolf-form wolfwalker villager: up to two nearby iron golems are sent after it. */
    private static void accuseNpc(ServerLevel level, Villager accuser, WolfwalkerNpc npc) {
        CompoundTag data = accuser.getPersistentData();
        long now = level.getGameTime();
        if (now - data.getLong(ACCUSED) < 900L) return;
        data.putLong(ACCUSED, now - 700L);                 // if the preacher of love calms things down, try again in 10 s
        if (!level.getEntitiesOfClass(Villager.class, accuser.getBoundingBox().inflate(16.0D, 8.0D, 16.0D),
                v -> preacherOf(v) == Preacher.LOVE && canTalk(v)).isEmpty()) return;
        int alerted = 0;
        for (IronGolem golem : level.getEntitiesOfClass(IronGolem.class, accuser.getBoundingBox().inflate(24.0D, 12.0D, 24.0D),
                g -> g.isAlive() && !g.isPlayerCreated() && g.getTarget() == null)) {
            if (alerted >= 2) break;
            golem.setTarget(npc);
            golem.getPersistentData().putUUID(ALERTED_NPC, npc.getUUID());
            alerted++;
        }
        if (alerted == 0) return;
        data.putLong(ACCUSED, now);
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.distanceToSqr(accuser) <= 16.0D * 16.0D) {
                speak(player, accuser, Lang.tr("opinion.wolfwalkers.alarm"), SoundEvents.VILLAGER_NO);
            }
        }
    }

    /** A golem sent after a wolfwalker villager lets go when it turns back into a person, dies, or gets far away. */
    private static void golemTick(IronGolem golem) {
        if (golem.level().isClientSide || golem.tickCount % 20 != 11) return;
        CompoundTag data = golem.getPersistentData();
        if (!data.hasUUID(ALERTED_NPC)) return;
        boolean keep = golem.isAlive() && golem.getTarget() instanceof WolfwalkerNpc npc && npc.isAlive() && npc.isWolfForm()
                && npc.getUUID().equals(data.getUUID(ALERTED_NPC)) && golem.distanceToSqr(npc) <= 30.0D * 30.0D;
        if (keep) return;
        if (golem.getTarget() instanceof WolfwalkerNpc) golem.setTarget(null);
        data.remove(ALERTED_NPC);
    }

    /** Trading with a wolf-form player: hostile ones refuse, wary ones charge more, friendly ones give a discount. */
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getTarget() instanceof Villager villager)) return;
        Player player = event.getEntity();
        if (villager.level().isClientSide || !ModEffects.isWolf(player)) return;   // only the server knows what it thinks
        if (isScenery(villager)) return;                                           // scenery has no opinion
        int opinion = opinionOf(villager);
        if (opinion <= MIN) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            if (player instanceof ServerPlayer serverPlayer) {
                speak(serverPlayer, villager, refuseLine(villager.getRandom()), SoundEvents.VILLAGER_NO);
                ((ServerLevel) villager.level()).sendParticles(ParticleTypes.ANGRY_VILLAGER, villager.getX(),
                        villager.getEyeY() + 0.4D, villager.getZ(), 3, 0.25D, 0.1D, 0.25D, 0.0D);
            }
            return;
        }
        int reputation = villager.getGossips().getReputation(player.getUUID(), type -> true);
        int target = opinion == -1 ? -50 : opinion == 1 ? 40 : opinion == 2 ? 120 : 0;
        if (opinion == -1 && reputation > target) {
            villager.getGossips().add(player.getUUID(), GossipType.MINOR_NEGATIVE, 25);
        } else if (opinion > 0 && reputation < target) {
            villager.getGossips().add(player.getUUID(), GossipType.MINOR_POSITIVE, 25);
        }
    }

    // ---------------------------------------------------------------- what is said and done around a player
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 40 != 13 || player.isSpectator()) return;
        ServerLevel level = player.serverLevel();
        List<Villager> villagers = level.getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(16.0D, 8.0D, 16.0D),
                VillagerOpinions::canTalk);
        if (villagers.isEmpty()) return;
        long now = level.getGameTime();
        boolean wolf = ModEffects.isWolf(player);

        List<Villager> hatePreachers = new ArrayList<>();
        List<Villager> lovePreachers = new ArrayList<>();
        List<Villager> dualPreachers = new ArrayList<>();
        for (Villager v : villagers) {
            Preacher type = preacherOf(v);
            if (type == Preacher.HATE) hatePreachers.add(v);
            if (type == Preacher.LOVE) lovePreachers.add(v);
            if (type == Preacher.DUAL) dualPreachers.add(v);
        }

        for (Villager preacher : hatePreachers) preach(level, preacher, villagers, Preacher.HATE, now);
        for (Villager preacher : lovePreachers) preach(level, preacher, villagers, Preacher.LOVE, now);
        for (Villager preacher : dualPreachers) preach(level, preacher, villagers, Preacher.DUAL, now);

        if (!wolf) return;
        incite(level, player, villagers, !lovePreachers.isEmpty(), now);
        chatter(player, villagers, now);
    }

    /** A preacher says its piece to everybody within 16 blocks, and nudges the opinion of one neighbour. */
    private static void preach(ServerLevel level, Villager preacher, List<Villager> villagers, Preacher type, long now) {
        CompoundTag data = preacher.getPersistentData();
        RandomSource random = preacher.getRandom();
        if (now - data.getLong(SPOKE) >= 600L) {
            data.putLong(SPOKE, now);
            // The preacher of both paths speaks his own words a third of the time and otherwise argues one side, then the other.
            int mode = type == Preacher.DUAL ? random.nextInt(3) : -1;
            Preacher voice = type != Preacher.DUAL ? type : mode == 2 ? Preacher.LOVE : Preacher.HATE;
            String kind = voice == Preacher.HATE ? "hate" : "love";
            ChatFormatting color = type == Preacher.DUAL ? ChatFormatting.GOLD
                    : type == Preacher.HATE ? ChatFormatting.RED : ChatFormatting.LIGHT_PURPLE;
            SoundEvent sound = type == Preacher.DUAL ? SoundEvents.VILLAGER_CELEBRATE
                    : type == Preacher.HATE ? SoundEvents.VILLAGER_NO : SoundEvents.VILLAGER_YES;
            for (ServerPlayer listener : level.players()) {
                if (listener.isSpectator() || listener.distanceToSqr(preacher) > 16.0D * 16.0D) continue;
                Component line;
                if (type == Preacher.DUAL && mode == 0) {
                    line = Lang.tr("opinion.wolfwalkers.preacher_dual." + random.nextInt(DUAL_LINES));
                } else {
                    boolean directed = ModEffects.isWolf(listener) && random.nextInt(3) != 0;
                    line = directed
                            ? Lang.tr("opinion.wolfwalkers.preacher_" + kind + ".wolf." + random.nextInt(voice == Preacher.HATE ? HATE_AT_WOLF : LOVE_AT_WOLF))
                            : Lang.tr("opinion.wolfwalkers.preacher_" + kind + "." + random.nextInt(voice == Preacher.HATE ? HATE_LINES : LOVE_LINES));
                }
                speak(listener, preacher, line.copy().withStyle(color), sound);
            }
            level.sendParticles(type == Preacher.DUAL ? ParticleTypes.ENCHANT
                            : type == Preacher.HATE ? ParticleTypes.ANGRY_VILLAGER : ParticleTypes.HEART,
                    preacher.getX(), preacher.getEyeY() + 0.5D, preacher.getZ(), 4, 0.3D, 0.2D, 0.3D, 0.0D);
        }
        if (now - data.getLong(NUDGED) >= 400L) {
            data.putLong(NUDGED, now);
            List<Villager> listeners = new ArrayList<>();
            for (Villager v : villagers) {
                if (v != preacher && preacherOf(v) == Preacher.NONE && v.distanceToSqr(preacher) <= 16.0D * 16.0D) listeners.add(v);
            }
            if (!listeners.isEmpty() && random.nextInt(2) == 0) {
                Villager v = listeners.get(random.nextInt(listeners.size()));
                int step;
                if (type == Preacher.DUAL) {
                    // hearing both sides breeds doubt: he pulls a neighbour one step towards the middle (or stirs a doubter either way)
                    int current = opinionOf(v);
                    step = current > 0 ? -1 : current < 0 ? 1 : (random.nextBoolean() ? 1 : -1);
                } else {
                    step = type == Preacher.HATE ? -1 : 1;
                }
                setOpinion(v, opinionOf(v) + step);
            }
        }
    }

    /** Ordinary villagers comment on the wolfwalker next to them, one at a time, in the voice of their opinion. */
    private static void chatter(ServerPlayer player, List<Villager> villagers, long now) {
        CompoundTag playerData = player.getPersistentData();
        if (now - playerData.getLong(HEARD) < 240L) return;
        Villager nearest = null;
        double best = 10.0D * 10.0D;
        for (Villager v : villagers) {
            if (preacherOf(v) != Preacher.NONE || now - v.getPersistentData().getLong(SPOKE) < 900L) continue;
            if (!v.hasLineOfSight(player)) continue;                 // nobody comments on what is behind a wall
            double d = v.distanceToSqr(player);
            if (d < best) { best = d; nearest = v; }
        }
        if (nearest == null) return;
        int opinion = opinionOf(nearest);
        RandomSource random = nearest.getRandom();
        nearest.getPersistentData().putLong(SPOKE, now);
        playerData.putLong(HEARD, now);
        int index = opinion - MIN;
        Component line = Lang.tr("opinion.wolfwalkers.line." + index + "." + random.nextInt(LINE_COUNT[index]));
        SoundEvent sound = opinion <= -2 ? SoundEvents.VILLAGER_NO : opinion >= 1 ? SoundEvents.VILLAGER_YES : SoundEvents.VILLAGER_AMBIENT;
        speak(player, nearest, line, sound);
    }

    /**
     * A hostile villager (or the preacher of hate) points a wolf-form player out to the iron golems nearby, unless
     * the player is at peace or the preacher of love is there to calm everybody.
     *
     * Only golems that THIS MOD sent after the player (they carry a mark) are ever called off, and only when the
     * player is at peace, or the preacher of love is near and the golem is still more than 8 blocks away, or the
     * player got far away. A golem that is angry for any other reason (you hit it or a villager, or it was already
     * hunting you) is never touched: before, any golem hunting a wolf-form player lost its target every two seconds
     * whenever a preacher of love was in the village, so it walked up to you and never struck.
     */
    private static void incite(ServerLevel level, ServerPlayer player, List<Villager> villagers, boolean loveHere, long now) {
        List<IronGolem> golems = level.getEntitiesOfClass(IronGolem.class, player.getBoundingBox().inflate(40.0D, 16.0D, 40.0D),
                g -> g.isAlive() && !g.isPlayerCreated());
        boolean peace = ModEffects.hasPeace(player);
        boolean calm = loveHere || peace;
        for (IronGolem golem : golems) {
            if (golem.getTarget() != player || !alertedBy(golem, player)) continue;
            boolean provoked = golem.getLastHurtByMob() == player && golem.tickCount - golem.getLastHurtByMobTimestamp() < 600;
            double distance = golem.distanceToSqr(player);
            if (!provoked && (peace || distance > 30.0D * 30.0D || (calm && distance > 8.0D * 8.0D))) {
                golem.setTarget(null);
                golem.getPersistentData().remove(ALERTED);
            }
        }
        if (calm || now - player.getPersistentData().getLong(INCITED) < 900L) return;
        Villager accuser = null;
        for (Villager v : villagers) {
            if (opinionOf(v) <= MIN && v.distanceToSqr(player) <= 12.0D * 12.0D && v.hasLineOfSight(player)) {
                accuser = v;
                break;
            }
        }
        if (accuser == null) return;
        int alerted = 0;
        for (IronGolem golem : golems) {
            if (golem.getTarget() == null && golem.distanceToSqr(accuser) <= 24.0D * 24.0D && alerted < 2) {
                golem.setTarget(player);
                golem.getPersistentData().putUUID(ALERTED, player.getUUID());
                alerted++;
            }
        }
        if (alerted > 0) {
            player.getPersistentData().putLong(INCITED, now);
            speak(player, accuser, Lang.tr("opinion.wolfwalkers.alarm"), SoundEvents.VILLAGER_NO);
        }
    }

    private static boolean alertedBy(IronGolem golem, ServerPlayer player) {
        CompoundTag data = golem.getPersistentData();
        return data.hasUUID(ALERTED) && data.getUUID(ALERTED).equals(player.getUUID());
    }

    // ---------------------------------------------------------------- speaking
    /** A line in the voice of this villager's opinion of wolfwalkers (the same lines it says when a wolf walks past). */
    public static Component opinionLine(Villager villager) {
        int index = opinionOf(villager) - MIN;
        return Lang.tr("opinion.wolfwalkers.line." + index + "." + villager.getRandom().nextInt(LINE_COUNT[index]));
    }

    public static Component refuseLine(RandomSource random) {
        return Lang.tr("opinion.wolfwalkers.refuse." + random.nextInt(REFUSE_LINES));
    }

    /** Sends "&lt;Name (Opinion)&gt; line" to the player and plays the villager's voice. */
    private static void speak(ServerPlayer player, Villager villager, Component line, SoundEvent sound) {
        if (isDecoration(villager)) return;
        Component name = villager.getDisplayName();
        Component header;
        if (preacherOf(villager) == Preacher.NONE) {
            header = Component.literal("<").append(name).append(" (")
                    .append(Lang.tr("opinion.wolfwalkers.label." + (opinionOf(villager) - MIN))).append(")> ");
        } else {
            header = Component.literal("<").append(name).append("> ");
        }
        player.sendSystemMessage(header.copy().append(line));
        if (sound != null) villager.playSound(sound, 1.0F, 1.0F);
    }
}
