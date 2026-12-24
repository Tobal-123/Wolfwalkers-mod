package com.example.wolfwalkers.variant;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.network.ModNetwork;
import com.example.wolfwalkers.network.WolfVariantPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

/**
 * Variants of the VANILLA wolf (minecraft:wolf). The variant lives in the entity's Forge persistent data, so it is
 * saved with the wolf (and with the Totem's fallen wolves). Wolves that existed before have none and stay PALE.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class VanillaWolfVariants {
    private static final String KEY = "WwVanillaVariant";

    private VanillaWolfVariants() { }

    public static VanillaVariant get(Entity wolf) {
        return VanillaVariant.byId(wolf.getPersistentData().getString(KEY));
    }

    private static void set(Entity wolf, VanillaVariant variant) {
        wolf.getPersistentData().putString(KEY, variant.id());
    }

    /** Natural spawns, world generation, spawn eggs and /summon: the biome decides. */
    @SubscribeEvent
    public static void onSpawn(MobSpawnEvent.FinalizeSpawn event) {
        Entity entity = event.getEntity();
        if (entity.getType() != EntityType.WOLF || entity.getPersistentData().contains(KEY)) return;
        set(entity, VanillaVariant.forBiome(event.getLevel().getBiome(entity.blockPosition())));
    }

    /** A vanilla pup takes the variant of one of its vanilla parents. */
    @SubscribeEvent
    public static void onBaby(BabyEntitySpawnEvent event) {
        Entity child = event.getChild();
        if (child == null || child.getType() != EntityType.WOLF) return;
        Entity a = event.getParentA();
        Entity b = event.getParentB();
        Entity from = a.getType() == EntityType.WOLF ? a : b;
        if (a.getType() == EntityType.WOLF && b.getType() == EntityType.WOLF && child.level().random.nextBoolean()) {
            from = b;
        }
        set(child, get(from));
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Wolf wolf && wolf.getType() == EntityType.WOLF
                && event.getEntity() instanceof ServerPlayer player) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new WolfVariantPacket(wolf.getId(), get(wolf).id()));
        }
    }
}
