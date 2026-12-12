package com.example.wolfwalkers.pack;

import com.example.wolfwalkers.pack.WolfPackData.Member;
import com.example.wolfwalkers.pack.WolfPackData.Pack;
import com.example.wolfwalkers.registry.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * The pack "brain". Nothing here runs per wolf per tick: one pass per second per dimension handles all packs
 * (formation, leader, plans, companions, voices), and protection is event-driven. Wolves are never searched
 * for in the world: packs keep their own list of the wolves that are loaded.
 */
public final class PackBrain {
    static final double JOIN_RADIUS = 16.0D;
    static final double HEARING = 32.0D;
    static final double PROTECT_RADIUS = 24.0D;
    private static final int PERIOD = 20;           // ticks between passes (1 second)

    private PackBrain() { }

    // ------------------------------------------------------------------ one pass per second
    public static void tick(ServerLevel level) {
        long now = level.getGameTime();
        if (now % PERIOD != 0) return;
        WolfPackData data = WolfPackData.get(level);
        if (data.isIdle()) return;

        for (Wolf w : data.looseWolves()) {
            if (w.isRemoved()) data.dropLoose(w.getUUID());
        }
        if (now % 100 == 0) formPacks(data);
        for (Wolf w : data.looseWolves()) {
            if (!w.isRemoved() && w.isAlive()) WolfNeeds.maybeUpdate(w, null, now);
        }
        for (Pack pack : data.packs()) {
            tickPack(level, data, pack, now);
        }
    }

    private static boolean eligible(Wolf w) {
        return w.isAlive() && !w.isRemoved() && WolfTraits.of(w).social >= WolfTraits.LONER;
    }

    /** Loose wolves look for a nearby pack to join, or for another loose wolf to start one with. No world searches. */
    private static void formPacks(WolfPackData data) {
        for (Wolf w : data.looseWolves()) {
            if (w.isRemoved() || !w.isAlive() || data.isPacked(w.getUUID())) continue;
            UUID owner = w.getOwnerUUID();
            if (owner != null) {                       // tamed wolves always belong to their owner's pack
                Pack own = data.packOfOwner(owner);
                if (own == null) data.createSolo(w);
                else if (own.size() < WolfPackData.MAX_MEMBERS) data.join(own, w);
                continue;
            }
            if (!eligible(w)) continue;
            Pack best = null;
            double bestD = JOIN_RADIUS * JOIN_RADIUS;
            for (Pack p : data.packs()) {
                if (p.size() >= WolfPackData.MAX_MEMBERS || !Objects.equals(p.owner, w.getOwnerUUID())) continue;
                for (Wolf m : p.loaded.values()) {
                    if (m.level() != w.level()) continue;
                    double d = w.distanceToSqr(m);
                    if (d < bestD) { bestD = d; best = p; }
                }
            }
            if (best != null) {
                data.join(best, w);
                continue;
            }
            Wolf mate = null;
            bestD = JOIN_RADIUS * JOIN_RADIUS;
            for (Wolf o : data.looseWolves()) {
                if (o == w || !eligible(o) || data.isPacked(o.getUUID())) continue;
                if (!Objects.equals(o.getOwnerUUID(), w.getOwnerUUID())) continue;
                double d = w.distanceToSqr(o);
                if (d < bestD) { bestD = d; mate = o; }
            }
            if (mate != null) data.create(w, mate);
        }
    }

    private static void tickPack(ServerLevel level, WolfPackData data, Pack pack, long now) {
        // 1. validate the loaded wolves; a wolf whose owner changed (e.g. it was tamed) leaves the pack
        List<Wolf> misfits = new ArrayList<>();
        Iterator<Wolf> it = pack.loaded.values().iterator();
        while (it.hasNext()) {
            Wolf w = it.next();
            if (w.isRemoved() || !w.isAlive() || w.level() != level) { it.remove(); continue; }
            if (!Objects.equals(w.getOwnerUUID(), pack.owner)) misfits.add(w);
        }
        for (Wolf w : misfits) data.detach(w);
        if (pack.loaded.isEmpty()) return;
        for (Wolf w : pack.loaded.values()) WolfNeeds.maybeUpdate(w, pack, now);

        RandomSource rnd = level.getRandom();
        double cx = 0, cy = 0, cz = 0;
        for (Wolf w : pack.loaded.values()) { cx += w.getX(); cy += w.getY(); cz += w.getZ(); }
        int n = pack.loaded.size();
        BlockPos center = BlockPos.containing(cx / n, cy / n, cz / n);
        if (pack.territory.distSqr(center) > 40 * 40) {
            pack.territory = center;           // the pack moved for good: its territory moves with it
            data.setDirty();
        }

        // 2. leader: the most brave and sociable loaded wolf
        UUID leader = null;
        int bestLead = -1;
        for (Map.Entry<UUID, Wolf> e : pack.loaded.entrySet()) {
            int lead = WolfTraits.of(e.getValue()).leadership();
            if (lead > bestLead || (lead == bestLead && leader != null && e.getKey().compareTo(leader) < 0)) {
                bestLead = lead; leader = e.getKey();
            }
        }
        pack.leader = leader;

        // 3. companions (every 5 s)
        if (now % 100 == 40) updateBonds(data, pack);

        // 4. wild packs live on their own: rest, roam, talk. Tamed packs wait for their owner (see commands).
        if (pack.owner != null) return;
        boolean night = level.isNight();

        if (now >= pack.nextRestRoll) {
            pack.nextRestRoll = now + 600 + rnd.nextInt(1200);
            int restful = 0;
            for (Wolf w : pack.loaded.values()) restful += WolfTraits.of(w).restful;
            restful /= n;
            float chance = (night ? 0.55F : 0.2F) * (0.5F + restful / 100.0F);
            if (now >= pack.restUntil && rnd.nextFloat() < chance) {
                pack.restUntil = now + (night ? 700 : 300) + rnd.nextInt(500);
                pack.destination = null;
                Wolf lead = leader == null ? null : pack.loaded.get(leader);
                pack.restSpot = lead == null ? null : findRestSpot(level, lead.blockPosition(), rnd);
            }
        }
        if (!pack.isResting(now) && now >= pack.nextDestRoll) {
            pack.nextDestRoll = now + 400 + rnd.nextInt(800);
            int roam = 0;
            for (Wolf w : pack.loaded.values()) roam += WolfTraits.of(w).roam;
            roam /= n;
            pack.destination = pickDestination(level, pack.territory, 8 + roam / 5, rnd);
            pack.destinationUntil = now + 600;
        }
        voices(level, pack, now, night, rnd);
    }

    // ------------------------------------------------------------------ companions
    private static void updateBonds(WolfPackData data, Pack pack) {
        boolean changed = false;
        for (Map.Entry<UUID, Wolf> e : pack.loaded.entrySet()) {
            Member m = pack.members.get(e.getKey());
            if (m == null) continue;
            UUID near = null;
            double nd = 100.0D;      // 10 blocks
            for (Map.Entry<UUID, Wolf> o : pack.loaded.entrySet()) {
                if (o.getKey().equals(e.getKey())) continue;
                double d = e.getValue().distanceToSqr(o.getValue());
                if (d < nd) { nd = d; near = o.getKey(); }
            }
            int before = m.bondValue;
            UUID bondBefore = m.bond;
            if (near == null) {
                m.bondValue = Math.max(0, m.bondValue - 1);
            } else if (near.equals(m.bond)) {
                m.bondValue = Math.min(100, m.bondValue + 4);
            } else if (m.bond == null || m.bondValue <= 0) {
                m.bond = near;
                m.bondValue = 5;
            } else {
                m.bondValue -= 2;
            }
            if (m.bondValue <= 0) { m.bond = null; m.bondValue = 0; }
            if (before != m.bondValue || !Objects.equals(bondBefore, m.bond)) changed = true;
        }
        if (changed) data.setDirty();
    }

    // ------------------------------------------------------------------ voices
    private static void voices(ServerLevel level, Pack pack, long now, boolean night, RandomSource rnd) {
        for (Map.Entry<UUID, Wolf> e : pack.loaded.entrySet()) {
            UUID id = e.getKey();
            Wolf w = e.getValue();
            Long reply = pack.replyAt.get(id);
            if (reply != null && now >= reply) {
                pack.replyAt.remove(id);
                level.playSound(null, w.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.NEUTRAL,
                        0.6F, 1.15F + rnd.nextFloat() * 0.2F);
            }
            Long next = pack.nextVoice.get(id);
            if (next == null) {
                pack.nextVoice.put(id, now + 600 + rnd.nextInt(2400));
                continue;
            }
            if (now < next) continue;
            WolfTraits t = WolfTraits.of(w);
            pack.nextVoice.put(id, now + (long) (1800 + rnd.nextInt(3600)) * 100L / (30 + t.vocal));
            if (w.getTarget() != null || w.isInSittingPose()) continue;
            if (!night && rnd.nextInt(3) != 0) continue;     // wolves call mostly at night
            howl(level, pack, id, w, now, rnd);
        }
    }

    private static void howl(ServerLevel level, Pack pack, UUID caller, Wolf w, long now, RandomSource rnd) {
        level.playSound(null, w.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.NEUTRAL,
                1.0F, 0.9F + rnd.nextFloat() * 0.3F);
        pack.callPos = w.blockPosition();
        pack.callUntil = now + 300;
        for (Map.Entry<UUID, Wolf> o : pack.loaded.entrySet()) {
            if (o.getKey().equals(caller) || o.getValue().distanceToSqr(w) > HEARING * HEARING) continue;
            if (rnd.nextInt(100) < WolfTraits.of(o.getValue()).social) {
                pack.replyAt.put(o.getKey(), now + 30 + rnd.nextInt(50));
                o.getValue().getLookControl().setLookAt(w, 30.0F, 30.0F);
            }
        }
    }

    // ------------------------------------------------------------------ places
    @Nullable
    private static BlockPos pickDestination(ServerLevel level, BlockPos territory, int radius, RandomSource rnd) {
        for (int i = 0; i < 6; i++) {
            double angle = rnd.nextDouble() * Math.PI * 2;
            double dist = 6 + rnd.nextDouble() * Math.max(2, radius);
            BlockPos flat = new BlockPos(territory.getX() + (int) (Math.cos(angle) * dist), 0,
                    territory.getZ() + (int) (Math.sin(angle) * dist));
            if (!level.hasChunkAt(flat)) continue;
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, flat);
            if (Math.abs(top.getY() - territory.getY()) > 8) continue;
            BlockState below = level.getBlockState(top.below());
            if (!below.getFluidState().isEmpty() || !below.isFaceSturdy(level, top.below(), Direction.UP)) continue;
            return top;
        }
        return null;
    }

    /** A sheltered, quiet spot near the anchor: solid floor, free space, preferably roofed and next to walls. */
    @Nullable
    static BlockPos findRestSpot(ServerLevel level, BlockPos anchor, RandomSource rnd) {
        BlockPos best = null;
        int bestScore = -1;
        for (int i = 0; i < 10; i++) {
            BlockPos p = anchor.offset(rnd.nextInt(13) - 6, rnd.nextInt(5) - 2, rnd.nextInt(13) - 6);
            if (!level.hasChunkAt(p)) continue;
            BlockState below = level.getBlockState(p.below());
            if (!below.isFaceSturdy(level, p.below(), Direction.UP)) continue;
            if (below.is(Blocks.MAGMA_BLOCK) || below.is(Blocks.CAMPFIRE) || below.is(Blocks.SOUL_CAMPFIRE)
                    || below.is(Blocks.CACTUS)) continue;
            BlockState here = level.getBlockState(p);
            if (!here.getCollisionShape(level, p).isEmpty() || !here.getFluidState().isEmpty()) continue;
            if (!level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) continue;
            int score = 0;
            if (!level.canSeeSky(p)) score += 3;
            int walls = 0;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (level.getBlockState(p.relative(d)).isFaceSturdy(level, p.relative(d), d.getOpposite())) walls++;
            }
            score += Math.min(walls, 2);
            if (level.getBrightness(LightLayer.BLOCK, p) > 12) score -= 3;
            if (score > bestScore) { bestScore = score; best = p; }
        }
        return best;
    }

    // ------------------------------------------------------------------ where should this wolf walk? (used by the goal)
    @Nullable
    static BlockPos wanderTarget(Wolf wolf, Pack pack, long now) {
        WolfTraits t = WolfTraits.of(wolf);
        // answer a call
        if (pack.callPos != null && now < pack.callUntil && t.social >= 40
                && wolf.distanceToSqr(pack.callPos.getX(), pack.callPos.getY(), pack.callPos.getZ()) > 14 * 14) {
            return pack.callPos;
        }
        // follow the companion
        Member m = pack.members.get(wolf.getUUID());
        if (m != null && m.bond != null && m.bondValue >= 30 && t.social >= 35) {
            Wolf partner = pack.loaded.get(m.bond);
            if (partner != null && partner.isAlive() && wolf.distanceToSqr(partner) > 7 * 7) {
                return partner.blockPosition();
            }
        }
        // join the walk of the pack (homebodies and independent wolves stay out of it)
        if (pack.destination != null && now < pack.destinationUntil && t.roam >= 25 && t.social >= 30) {
            int h = wolf.getUUID().hashCode();
            return pack.destination.offset((h & 7) - 3, 0, ((h >> 3) & 7) - 3);
        }
        return null;
    }

    // ------------------------------------------------------------------ alert: a packmate is gravely wounded
    /** Called when a wolf drops below the wounded threshold. Tells the player and calls the pack. */
    public static void alertWounded(ServerLevel level, Wolf wolf) {
        long now = level.getGameTime();
        var data = wolf.getPersistentData();
        if (now - data.getLong("WwAlert") < 600 && data.contains("WwAlert")) return;   // no spam
        data.putLong("WwAlert", now);

        net.minecraft.network.chat.Component msg = net.minecraft.network.chat.Component.translatable(
                        "message.wolfwalkers.pack.help", wolf.getDisplayName(),
                        wolf.getBlockX(), wolf.getBlockY(), wolf.getBlockZ())
                .withStyle(net.minecraft.ChatFormatting.RED);
        if (wolf.isTame()) {
            if (wolf.getOwner() instanceof net.minecraft.server.level.ServerPlayer owner) {
                owner.sendSystemMessage(msg);
                owner.playNotifySound(SoundEvents.WOLF_WHINE, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
        } else {
            for (net.minecraft.server.level.ServerPlayer p : level.players()) {     // only wolf-kin understand wild wolves
                if (ModEffects.isWolf(p) && p.distanceToSqr(wolf) < 32 * 32) p.sendSystemMessage(msg);
            }
        }
        level.playSound(null, wolf.blockPosition(), SoundEvents.WOLF_WHINE, SoundSource.NEUTRAL, 1.0F, 0.9F);

        Pack pack = WolfPackData.get(level).packOf(wolf.getUUID());
        if (pack == null) return;
        pack.callPos = wolf.blockPosition();                // wild packmates answer the call (see wanderTarget)
        pack.callUntil = now + 300;
        for (Wolf ally : pack.loaded.values()) {            // protectors run to the wounded one
            if (ally == wolf || !ally.isAlive() || ally.distanceToSqr(wolf) > HEARING * HEARING) continue;
            if (ally.isTame() && WolfOrder.of(ally) == WolfOrder.PROTECT && ally.getTarget() == null
                    && ally.distanceToSqr(wolf) > 25.0D) {
                ally.getNavigation().moveTo(wolf, 1.2D);
            }
        }
    }

    // ------------------------------------------------------------------ protection (event driven, no polling)
    public static void onMemberHurt(ServerLevel level, Wolf hurt, LivingEntity attacker) {
        WolfPackData data = WolfPackData.get(level);
        Pack pack = data.packOf(hurt.getUUID());
        if (pack == null || attacker == hurt) return;
        long now = level.getGameTime();
        if (now - pack.lastProtect < 20) return;
        if (pack.members.containsKey(attacker.getUUID())) return;
        if (pack.owner != null) {
            if (pack.owner.equals(attacker.getUUID())) return;
            if (attacker instanceof TamableAnimal pet && pack.owner.equals(pet.getOwnerUUID())) return;
        }
        if (attacker instanceof Player p && (p.isCreative() || p.isSpectator() || ModEffects.hasPeace(p))) return;
        pack.lastProtect = now;
        for (Wolf ally : pack.loaded.values()) {
            if (ally == hurt || !ally.isAlive() || ally.isBaby() || ally.getTarget() != null) continue;
            if (ally.isOrderedToSit() || ally.distanceToSqr(hurt) > PROTECT_RADIUS * PROTECT_RADIUS) continue;
            if (WolfTraits.of(ally).courage <= 20) continue;      // cowardly / pacifist / shy wolves do not fight
            ally.setTarget(attacker);
        }
    }
}
