package com.example.wolfwalkers.pack;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Wolf packs of one dimension. Saved with the world (so packs survive closing and reopening it).
 * Only light data is saved (who belongs to which pack, territory, companions). What is "loaded right now"
 * and the short-term plans of a pack are runtime-only and are rebuilt as wolves join the level.
 */
public class WolfPackData extends SavedData {
    public static final String NAME = "wolfwalkers_packs";
    public static final int MAX_MEMBERS = 20;

    /** One member of a pack: who it is bonded to (its companion) and how strongly (0..100). */
    public static final class Member {
        @Nullable public UUID bond;
        public int bondValue;
    }

    public static final class Pack {
        public final UUID id;
        @Nullable public final UUID owner;          // null = wild pack; otherwise all members are tamed by this player
        public BlockPos territory;
        public final Map<UUID, Member> members = new LinkedHashMap<>();

        // ---- runtime only (not saved)
        final Map<UUID, Wolf> loaded = new HashMap<>();
        final Map<UUID, Long> nextVoice = new HashMap<>();
        final Map<UUID, Long> replyAt = new HashMap<>();
        @Nullable UUID leader;
        long restUntil, nextRestRoll, nextDestRoll, destinationUntil, callUntil, lastProtect;
        @Nullable BlockPos destination, restSpot, callPos;

        Pack(UUID id, @Nullable UUID owner, BlockPos territory) {
            this.id = id;
            this.owner = owner;
            this.territory = territory;
        }

        public int size() { return members.size(); }
        public int loadedCount() { return loaded.size(); }
        public boolean isResting(long now) { return now < restUntil; }
        @Nullable public UUID leader() { return leader; }
        public Collection<Wolf> loadedWolves() { return loaded.values(); }
    }

    /**
     * Totem progress of one player: which powers were claimed, when the last wolf was called back, and the wolves
     * that fell (their saved data, newest last). Kept per player, so breaking and re-placing a totem changes nothing.
     */
    /** What the totem remembers about a wolf bound to it (so its needs can be seen even while it is far away). */
    public static final class Bound {
        public String name = "";
        public float health, maxHealth;
        public int hunger, thirst, energy, company;
        public long totem, seen;
        /** Last known position (the locator in the totem menu). */
        public int x, y, z;
    }

    public static final class Progress {
        public final Map<UUID, Bound> bound = new LinkedHashMap<>();
        public int claimed;                    // bit i = power i claimed
        public long lastRevive = -1;           // game time, -1 = never
        public final List<CompoundTag> fallen = new ArrayList<>();
    }
    public static final int MAX_FALLEN = 5;

    private final Map<UUID, Progress> progress = new HashMap<>();

    /** Straw beds taken by wolves right now (runtime only): bed -> wolf and the time the claim ends. */
    private final Map<Long, UUID> bedClaims = new HashMap<>();
    private final Map<Long, Long> bedClaimEnds = new HashMap<>();

    void claimBed(BlockPos bed, UUID wolf, long until) {
        bedClaims.put(bed.asLong(), wolf);
        bedClaimEnds.put(bed.asLong(), until);
    }

    void releaseBed(BlockPos bed, UUID wolf) {
        if (wolf.equals(bedClaims.get(bed.asLong()))) {
            bedClaims.remove(bed.asLong());
            bedClaimEnds.remove(bed.asLong());
        }
    }

    /** Who has this bed, or null if it is free (claims expire by themselves if the wolf stops renewing them). */
    @Nullable
    UUID bedClaimant(BlockPos bed, long now) {
        Long end = bedClaimEnds.get(bed.asLong());
        if (end == null || now > end) return null;
        return bedClaims.get(bed.asLong());
    }

    public Progress progressOf(UUID owner) {
        return progress.computeIfAbsent(owner, k -> new Progress());
    }

    /** A tamed wolf died: keep what is needed to call it back to the totem. */
    public void recordFallen(UUID owner, Wolf wolf) {
        CompoundTag tag = new CompoundTag();
        if (!wolf.save(tag)) return;
        Progress p = progressOf(owner);
        p.fallen.add(tag);
        while (p.fallen.size() > MAX_FALLEN) p.fallen.remove(0);
        setDirty();
    }

    private final Map<UUID, Pack> packs = new HashMap<>();
    private final Map<UUID, UUID> packOfWolf = new HashMap<>();
    /** Loaded wolves that belong to no pack (yet). Runtime only. */
    private final Map<UUID, Wolf> loose = new HashMap<>();

    public static WolfPackData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(WolfPackData::load, WolfPackData::new, NAME);
    }

    // ------------------------------------------------------------------ queries
    @Nullable
    public Pack packOf(UUID wolf) {
        UUID id = packOfWolf.get(wolf);
        return id == null ? null : packs.get(id);
    }

    public List<Pack> packs() { return new ArrayList<>(packs.values()); }

    /** The pack that belongs to a player (all of that player's tamed wolves), if any. */
    @Nullable
    public Pack packOfOwner(UUID owner) {
        for (Pack p : packs.values()) {
            if (owner.equals(p.owner)) return p;
        }
        return null;
    }
    Collection<Wolf> looseWolves() { return new ArrayList<>(loose.values()); }
    public int looseCount() { return loose.size(); }
    public boolean isIdle() { return packs.isEmpty() && loose.isEmpty(); }
    boolean isPacked(UUID wolf) { return packOfWolf.containsKey(wolf); }

    // ------------------------------------------------------------------ loading state
    void onJoin(Wolf wolf) {
        Pack pack = packOf(wolf.getUUID());
        if (pack != null) {
            pack.loaded.put(wolf.getUUID(), wolf);
        } else {
            loose.put(wolf.getUUID(), wolf);
        }
    }

    void onLeave(Wolf wolf) {
        loose.remove(wolf.getUUID());
        Pack pack = packOf(wolf.getUUID());
        if (pack != null) {
            pack.loaded.remove(wolf.getUUID());
            pack.nextVoice.remove(wolf.getUUID());
            pack.replyAt.remove(wolf.getUUID());
        }
    }

    // ------------------------------------------------------------------ membership
    Pack create(Wolf a, Wolf b) {
        Pack pack = new Pack(UUID.randomUUID(), a.getOwnerUUID(), a.blockPosition());
        packs.put(pack.id, pack);
        join(pack, a);
        join(pack, b);
        return pack;
    }

    Pack createSolo(Wolf wolf) {
        Pack pack = new Pack(UUID.randomUUID(), wolf.getOwnerUUID(), wolf.blockPosition());
        packs.put(pack.id, pack);
        join(pack, wolf);
        return pack;
    }

    void join(Pack pack, Wolf wolf) {
        loose.remove(wolf.getUUID());
        pack.members.put(wolf.getUUID(), new Member());
        pack.loaded.put(wolf.getUUID(), wolf);
        packOfWolf.put(wolf.getUUID(), pack.id);
        setDirty();
    }

    /** The wolf died or was removed for good. */
    public void removeMember(UUID wolf) {
        loose.remove(wolf);
        for (Progress pr : progress.values()) pr.bound.remove(wolf);
        UUID packId = packOfWolf.remove(wolf);
        if (packId == null) return;
        Pack pack = packs.get(packId);
        if (pack == null) return;
        pack.members.remove(wolf);
        pack.loaded.remove(wolf);
        pack.nextVoice.remove(wolf);
        pack.replyAt.remove(wolf);
        for (Member m : pack.members.values()) {
            if (wolf.equals(m.bond)) { m.bond = null; m.bondValue = 0; }
        }
        if (wolf.equals(pack.leader)) pack.leader = null;
        if (pack.members.isEmpty()) packs.remove(packId);
        setDirty();
    }

    /** The wolf is alive but no longer fits its pack (e.g. it was tamed): it becomes a loose wolf. */
    void detach(Wolf wolf) {
        removeMember(wolf.getUUID());
        loose.put(wolf.getUUID(), wolf);
    }

    void dropLoose(UUID wolf) { loose.remove(wolf); }

    // ------------------------------------------------------------------ save / load
    public static WolfPackData load(CompoundTag tag) {
        WolfPackData data = new WolfPackData();
        ListTag list = tag.getList("Packs", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag p = list.getCompound(i);
            if (!p.hasUUID("Id")) continue;
            UUID owner = p.hasUUID("Owner") ? p.getUUID("Owner") : null;
            Pack pack = new Pack(p.getUUID("Id"), owner, new BlockPos(p.getInt("TX"), p.getInt("TY"), p.getInt("TZ")));
            ListTag members = p.getList("Members", Tag.TAG_COMPOUND);
            for (int j = 0; j < members.size(); j++) {
                CompoundTag m = members.getCompound(j);
                if (!m.hasUUID("Id")) continue;
                Member member = new Member();
                if (m.hasUUID("Bond")) member.bond = m.getUUID("Bond");
                member.bondValue = m.getInt("BondValue");
                pack.members.put(m.getUUID("Id"), member);
                data.packOfWolf.put(m.getUUID("Id"), pack.id);
            }
            if (!pack.members.isEmpty()) data.packs.put(pack.id, pack);
        }
        ListTag prog = tag.getList("Progress", Tag.TAG_COMPOUND);
        for (int i = 0; i < prog.size(); i++) {
            CompoundTag t = prog.getCompound(i);
            if (!t.hasUUID("Owner")) continue;
            Progress p = new Progress();
            p.claimed = t.getInt("Claimed");
            p.lastRevive = t.contains("LastRevive") ? t.getLong("LastRevive") : -1;
            ListTag fallen = t.getList("Fallen", Tag.TAG_COMPOUND);
            for (int j = 0; j < fallen.size(); j++) p.fallen.add(fallen.getCompound(j));
            ListTag bound = t.getList("Bound", Tag.TAG_COMPOUND);
            for (int j = 0; j < bound.size(); j++) {
                CompoundTag bt = bound.getCompound(j);
                if (!bt.hasUUID("Id")) continue;
                Bound b = new Bound();
                b.name = bt.getString("Name");
                b.health = bt.getFloat("Hp");
                b.maxHealth = bt.getFloat("MaxHp");
                b.hunger = bt.getInt("H");
                b.thirst = bt.getInt("T");
                b.energy = bt.getInt("E");
                b.company = bt.getInt("C");
                b.totem = bt.getLong("Totem");
                b.seen = bt.getLong("Seen");
                b.x = bt.getInt("X");
                b.y = bt.getInt("Y");
                b.z = bt.getInt("Z");
                p.bound.put(bt.getUUID("Id"), b);
            }
            data.progress.put(t.getUUID("Owner"), p);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Pack pack : packs.values()) {
            CompoundTag p = new CompoundTag();
            p.putUUID("Id", pack.id);
            if (pack.owner != null) p.putUUID("Owner", pack.owner);
            p.putInt("TX", pack.territory.getX());
            p.putInt("TY", pack.territory.getY());
            p.putInt("TZ", pack.territory.getZ());
            ListTag members = new ListTag();
            for (Map.Entry<UUID, Member> e : pack.members.entrySet()) {
                CompoundTag m = new CompoundTag();
                m.putUUID("Id", e.getKey());
                if (e.getValue().bond != null) m.putUUID("Bond", e.getValue().bond);
                m.putInt("BondValue", e.getValue().bondValue);
                members.add(m);
            }
            p.put("Members", members);
            list.add(p);
        }
        tag.put("Packs", list);
        ListTag prog = new ListTag();
        for (Map.Entry<UUID, Progress> e : progress.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putUUID("Owner", e.getKey());
            t.putInt("Claimed", e.getValue().claimed);
            t.putLong("LastRevive", e.getValue().lastRevive);
            ListTag fallen = new ListTag();
            fallen.addAll(e.getValue().fallen);
            t.put("Fallen", fallen);
            ListTag bound = new ListTag();
            for (Map.Entry<UUID, Bound> be : e.getValue().bound.entrySet()) {
                CompoundTag bt = new CompoundTag();
                Bound b = be.getValue();
                bt.putUUID("Id", be.getKey());
                bt.putString("Name", b.name);
                bt.putFloat("Hp", b.health);
                bt.putFloat("MaxHp", b.maxHealth);
                bt.putInt("H", b.hunger);
                bt.putInt("T", b.thirst);
                bt.putInt("E", b.energy);
                bt.putInt("C", b.company);
                bt.putLong("Totem", b.totem);
                bt.putLong("Seen", b.seen);
                bt.putInt("X", b.x);
                bt.putInt("Y", b.y);
                bt.putInt("Z", b.z);
                bound.add(bt);
            }
            t.put("Bound", bound);
            prog.add(t);
        }
        tag.put("Progress", prog);
        return tag;
    }
}
