package com.example.wolfwalkers.pack;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.pack.WolfPackData.Pack;
import com.mojang.brigadier.Command;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Wires the pack system into the game: AI goals, bookkeeping, the once-per-second pass, protection, debug command. */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public class PackEvents {

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Wolf wolf)) return;
        boolean has = wolf.goalSelector.getAvailableGoals().stream()
                .anyMatch(g -> g.getGoal() instanceof PackWanderGoal);
        if (!has) {
            // vanilla stroll is priority 8, so these only take over when their own conditions are met
            wolf.goalSelector.addGoal(6, new PackRestGoal(wolf, true));
            wolf.goalSelector.addGoal(7, new PackRestGoal(wolf, false));
            wolf.goalSelector.addGoal(7, new PackWanderGoal(wolf));
        }
        WolfPackData.get(level).onJoin(wolf);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Wolf wolf)) return;
        WolfPackData data = WolfPackData.get(level);
        data.onLeave(wolf);
        // removed for good (not just unloaded with its chunk)
        if (wolf.getRemovalReason() != null && wolf.getRemovalReason().shouldDestroy()) {
            data.removeMember(wolf.getUUID());
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Wolf wolf && wolf.level() instanceof ServerLevel level) {
            WolfPackData.get(level).removeMember(wolf.getUUID());
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Wolf wolf) || !(wolf.level() instanceof ServerLevel level)) return;
        Entity source = event.getSource().getEntity();
        if (source instanceof LivingEntity attacker) {
            PackBrain.onMemberHurt(level, wolf, attacker);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        PackBrain.tick(level);
    }

    /** /wolfpack : shows the packs of the dimension (for testing). */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("wolfpack")
                .requires(src -> src.hasPermission(2))
                .executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    WolfPackData data = WolfPackData.get(level);
                    long now = level.getGameTime();
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.wolfwalkers.pack.summary",
                            data.packs().size(), data.looseCount()), false);
                    for (Pack pack : data.packs()) {
                        ctx.getSource().sendSuccess(() -> Component.translatable("command.wolfwalkers.pack.entry",
                                pack.id.toString().substring(0, 8), pack.size(), pack.loadedCount(),
                                pack.owner == null ? "wild" : "tamed",
                                pack.isResting(now) ? "resting" : "active",
                                pack.territory.getX(), pack.territory.getY(), pack.territory.getZ()), false);
                    }
                    return Command.SINGLE_SUCCESS;
                }));
    }
}
