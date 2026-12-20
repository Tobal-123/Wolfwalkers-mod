package com.example.wolfwalkers.entity;

import com.example.wolfwalkers.trader.TraderGoods;
import com.example.wolfwalkers.trader.Tents;
import com.example.wolfwalkers.trader.Traveler;
import com.example.wolfwalkers.trader.TravelerBrain;
import com.example.wolfwalkers.trader.TravelerState;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/**
 * Comerciante Wolfwalker errante: un Wolfwalker de verdad (de día persona, de noche lobo, mismo trato y mismos diálogos)
 * que no tiene hogar fijo: viaja de su aldea a una vanilla y acampa. Sus productos son los del mundo Wolfwalkers.
 */
public class WolfwalkerTrader extends WolfwalkerNpc implements Traveler {
    private TravelerState state = new TravelerState();

    public WolfwalkerTrader(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
    }

    @Override public TravelerState travelState() { return state; }
    @Override public boolean isWolfwalkerCulture() { return true; }

    /**
     * Un Wolfwalker normal vuelve a "su zona" (28 bloques alrededor de donde nació); un viajero no tiene zona.
     * Se ignora la que pone la clase base y se deja un radio enorme, con lo que nunca tira de él hacia atrás.
     */
    @Override
    public void restrictTo(BlockPos pos, int radius) {
        super.restrictTo(pos, 100_000);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        TravelerBrain.tick(this, this);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        this.setRole(WolfwalkerRole.FORAGER);       // piel de recolector: viste como quien anda por los bosques
        return result;
    }

    @Override
    protected void updateTrades() {
        TraderGoods.wolfwalkerTrader(this.getOffers(), this.random);
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable("entity.wolfwalkers.wolfwalker_trader");
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && this.level() instanceof ServerLevel server) Tents.dismantle(server, state);
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Traveler", state.save());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Traveler")) state = TravelerState.load(tag.getCompound("Traveler"));
    }
}
