package com.example.wolfwalkers.pack;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.Wolf;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Everything the mod remembers about one wolf (vanilla, wild or spirit). The persistent part lives in the wolf's
 * own NBT under "WwPack" (so it is saved and loaded with the wolf); the runtime part is only kept in memory.
 */
public final class WolfData {
    private static final String KEY = "WwPack";
    private static final Map<Wolf, WolfData> CACHE = new WeakHashMap<>();

    /** A relationship with another wolf: grows while they spend time together, fades when apart. */
    public static final class Bond {
        public final UUID id;
        public float affinity;

        public Bond(UUID id, float affinity) {
            this.id = id;
            this.affinity = affinity;
        }
    }

    // ---- persistent (0..100, 100 = fully satisfied)
    // NOTE: nothing in the mod reads or writes WolfData.hunger / thirst / energy / social (WolfData.of is not called
    // anywhere). The needs that are actually used live in WolfNeeds ("WwNeeds"); do not drain these fields too.
    public float hunger = 100.0F;
    public float thirst = 100.0F;
    public float energy = 100.0F;
    public float social = 70.0F;
    public WolfMode mode = WolfMode.FOLLOW;
    public UUID pack;
    public BlockPos home;
    public String homeDim = "";
    public boolean wasTame;
    public int lonely;
    public final List<Bond> bonds = new ArrayList<>();

    // ---- runtime
    public final WolfTraits traits;
    public int nearMates;
    public BlockPos callPos;
    public long callUntil;
    public long replyAt = -1L;
    public boolean resting;
    public BlockPos restSpot;
    public long drinkRetryAt;

    private WolfData(WolfTraits traits) {
        this.traits = traits;
    }

    public static WolfData of(Wolf wolf) {
        WolfData d = CACHE.get(wolf);
        if (d == null) {
            d = load(wolf);
            CACHE.put(wolf, d);
        }
        return d;
    }

    /** Called when the wolf leaves the level: writes it out one last time and frees the memory. */
    public static void forget(Wolf wolf) {
        WolfData d = CACHE.remove(wolf);
        if (d != null) d.save(wolf);
    }

    private static WolfData load(Wolf wolf) {
        WolfData d = new WolfData(WolfTraits.of(wolf));
        CompoundTag t = wolf.getPersistentData().getCompound(KEY);
        if (t.contains("Hunger")) {
            d.hunger = t.getFloat("Hunger");
            d.thirst = t.getFloat("Thirst");
            d.energy = t.getFloat("Energy");
            d.social = t.getFloat("Social");
            d.mode = WolfMode.byId(t.getInt("Mode"));
            if (t.hasUUID("Pack")) d.pack = t.getUUID("Pack");
            if (t.getBoolean("HasHome")) {
                d.home = new BlockPos(t.getInt("Hx"), t.getInt("Hy"), t.getInt("Hz"));
                d.homeDim = t.getString("HomeDim");
            }
            d.wasTame = t.getBoolean("WasTame");
            d.lonely = t.getInt("Lonely");
            ListTag list = t.getList("Bonds", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag b = list.getCompound(i);
                if (b.hasUUID("Id")) d.bonds.add(new Bond(b.getUUID("Id"), b.getFloat("A")));
            }
        } else {
            // First time we see this wolf: every wolf starts with slightly different needs.
            RandomSource r = wolf.getRandom();
            d.hunger = 55.0F + r.nextInt(45);
            d.thirst = 55.0F + r.nextInt(45);
            d.energy = 60.0F + r.nextInt(40);
            d.social = 50.0F + r.nextInt(40);
            d.wasTame = wolf.isTame();
        }
        return d;
    }

    public void save(Wolf wolf) {
        CompoundTag t = new CompoundTag();
        t.putFloat("Hunger", hunger);
        t.putFloat("Thirst", thirst);
        t.putFloat("Energy", energy);
        t.putFloat("Social", social);
        t.putInt("Mode", mode.ordinal());
        if (pack != null) t.putUUID("Pack", pack);
        t.putBoolean("HasHome", home != null);
        if (home != null) {
            t.putInt("Hx", home.getX());
            t.putInt("Hy", home.getY());
            t.putInt("Hz", home.getZ());
            t.putString("HomeDim", homeDim);
        }
        t.putBoolean("WasTame", wasTame);
        t.putInt("Lonely", lonely);
        ListTag list = new ListTag();
        for (Bond b : bonds) {
            CompoundTag bt = new CompoundTag();
            bt.putUUID("Id", b.id);
            bt.putFloat("A", b.affinity);
            list.add(bt);
        }
        t.put("Bonds", list);
        wolf.getPersistentData().put(KEY, t);
    }

    public Bond bond(UUID id, boolean create) {
        for (Bond b : bonds) {
            if (b.id.equals(id)) return b;
        }
        if (!create) return null;
        if (bonds.size() >= 4) {
            Bond weakest = bonds.get(0);
            for (Bond b : bonds) {
                if (b.affinity < weakest.affinity) weakest = b;
            }
            if (weakest.affinity > 15.0F) return null;
            bonds.remove(weakest);
        }
        Bond nb = new Bond(id, 0.0F);
        bonds.add(nb);
        return nb;
    }

    /** The wolf this one is closest to, if the relationship is at least {@code min}. */
    public UUID bestBond(float min) {
        Bond best = null;
        for (Bond b : bonds) {
            if (b.affinity >= min && (best == null || b.affinity > best.affinity)) best = b;
        }
        return best == null ? null : best.id;
    }

    public void clearSocialLife() {
        pack = null;
        lonely = 0;
        bonds.clear();
        callPos = null;
    }
}
