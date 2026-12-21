package com.example.wolfwalkers.entity;

import com.example.wolfwalkers.trader.TraderGoods;
import com.example.wolfwalkers.trader.Tents;
import com.example.wolfwalkers.trader.Traveler;
import com.example.wolfwalkers.trader.TravelerBrain;
import com.example.wolfwalkers.trader.TravelerState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.InteractGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Comerciante aldeano errante. Es un aldeano de verdad (mismo modelo, misma ventana de comercio) pero sin el cerebro
 * vanilla —que lo mandaría a su cama y su puesto de trabajo— y con el viaje de {@link TravelerBrain}.
 */
public class TravelingVillagerTrader extends Villager implements Traveler {
    private TravelerState state = new TravelerState();

    public TravelingVillagerTrader(EntityType<? extends Villager> type, Level level) {
        super(type, level);
        this.setCanPickUpLoot(false);
        this.setPersistenceRequired();
    }

    @Override public TravelerState travelState() { return state; }
    @Override public boolean isWolfwalkerCulture() { return false; }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 0.7D));
        this.goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        this.goalSelector.addGoal(9, new InteractGoal(this, Player.class, 3.0F, 1.0F));
        this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8.0F));
        this.goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    /** Sin el cerebro del aldeano: aquí solo manda el viaje. */
    @Override
    protected void customServerAiStep() {
        TravelerBrain.tick(this, this);
    }

    @Override public boolean canBreed() { return false; }

    @Override
    protected void updateTrades() {
        TraderGoods.villagerTrader(this.getOffers(), this.random);
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable("entity.wolfwalkers.traveling_villager");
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
        this.setPersistenceRequired();
    }
}
