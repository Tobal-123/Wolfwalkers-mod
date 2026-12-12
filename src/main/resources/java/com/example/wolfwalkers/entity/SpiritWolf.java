package com.example.wolfwalkers.entity;

import com.example.wolfwalkers.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;

import java.util.UUID;

/** A pale, softly glowing wolf of the Wolfwood. Behaves like a vanilla wolf and can be tamed with bones. */
public class SpiritWolf extends Wolf {
    public SpiritWolf(EntityType<? extends Wolf> type, Level level) {
        super(type, level);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide && this.random.nextInt(8) == 0) {
            this.level().addParticle(ParticleTypes.END_ROD,
                    this.getRandomX(0.6D), this.getRandomY(), this.getRandomZ(0.6D), 0.0D, 0.02D, 0.0D);
        }
    }

    @Override
    public Wolf getBreedOffspring(ServerLevel level, AgeableMob mate) {
        SpiritWolf pup = ModEntities.SPIRIT_WOLF.get().create(level);
        if (pup != null) {
            UUID owner = this.getOwnerUUID();
            if (owner != null) {
                pup.setOwnerUUID(owner);
                pup.setTame(true);
            }
        }
        return pup;
    }
}
