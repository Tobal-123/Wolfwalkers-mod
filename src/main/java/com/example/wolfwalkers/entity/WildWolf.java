package com.example.wolfwalkers.entity;

import com.example.wolfwalkers.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** A wolf with a fur coat (and optional glowing eyes). Behaves like a vanilla wolf. */
public class WildWolf extends Wolf {
    private static final EntityDataAccessor<Integer> COAT =
            SynchedEntityData.defineId(WildWolf.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> EYES =
            SynchedEntityData.defineId(WildWolf.class, EntityDataSerializers.INT);

    public WildWolf(EntityType<? extends Wolf> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(COAT, 0);
        this.entityData.define(EYES, 0);
    }

    public int getCoat() { return this.entityData.get(COAT); }
    public void setCoat(int coat) { this.entityData.set(COAT, Math.floorMod(coat, WolfCoat.COUNT)); }
    public int getEyes() { return this.entityData.get(EYES); }
    public void setEyes(int eyes) { this.entityData.set(EYES, Math.floorMod(eyes, WolfEyes.COUNT)); }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("WwCoat", getCoat());
        tag.putInt("WwEyes", getEyes());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(tag.getInt("WwCoat"));
        setEyes(tag.getInt("WwEyes"));
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        BlockPos pos = this.blockPosition();
        WolfCoat[] pool = poolFor(level.getBiome(pos), pos);
        // Wolves spawned in the same chunk mostly share a coat, so packs look like packs.
        RandomSource packRandom = RandomSource.create(new ChunkPos(pos).toLong());
        WolfCoat coat = this.random.nextFloat() < 0.75F
                ? pool[packRandom.nextInt(pool.length)]
                : pool[this.random.nextInt(pool.length)];
        setCoat(coat.ordinal());
        return result;
    }

    private static WolfCoat[] poolFor(Holder<Biome> biome, BlockPos pos) {
        if (biome.value().coldEnoughToSnow(pos)) {
            return new WolfCoat[]{WolfCoat.SNOWY, WolfCoat.SNOWY, WolfCoat.ASH};
        }
        if (biome.is(Biomes.DARK_FOREST)) {
            return new WolfCoat[]{WolfCoat.BLACK, WolfCoat.BLACK, WolfCoat.ASH, WolfCoat.SPOTTED};
        }
        if (biome.is(BiomeTags.IS_TAIGA)) {
            return new WolfCoat[]{WolfCoat.ASH, WolfCoat.TIMBER, WolfCoat.BLACK, WolfCoat.STRIPED};
        }
        return new WolfCoat[]{WolfCoat.TIMBER, WolfCoat.RUSSET, WolfCoat.STRIPED, WolfCoat.SPOTTED, WolfCoat.ASH};
    }

    @Override
    public Wolf getBreedOffspring(ServerLevel level, AgeableMob mate) {
        WildWolf pup = ModEntities.WILD_WOLF.get().create(level);
        if (pup != null) {
            UUID owner = this.getOwnerUUID();
            if (owner != null) {
                pup.setOwnerUUID(owner);
                pup.setTame(true);
            }
            boolean fromMate = mate instanceof WildWolf && this.random.nextBoolean();
            pup.setCoat(fromMate ? ((WildWolf) mate).getCoat() : this.getCoat());
        }
        return pup;
    }
}
