package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.variant.VanillaVariant;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** Client side memory of the vanilla wolves' variants, and their textures. */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID, value = Dist.CLIENT)
public final class ClientWolfVariants {
    private static final Map<Integer, VanillaVariant> VARIANTS = new HashMap<>();

    private ClientWolfVariants() { }

    public static void set(int entityId, String variant) {
        VARIANTS.put(entityId, VanillaVariant.byId(variant));
    }

    public static boolean isPale(Wolf wolf) {
        return VARIANTS.getOrDefault(wolf.getId(), VanillaVariant.PALE) == VanillaVariant.PALE;
    }

    /** El pelaje equivalente de un lobo vanilla (para saber dónde y de qué color son sus ojos). */
    public static com.example.wolfwalkers.entity.WolfCoat coat(Wolf wolf) {
        VanillaVariant v = VARIANTS.getOrDefault(wolf.getId(), VanillaVariant.PALE);
        return com.example.wolfwalkers.entity.WolfCoat.valueOf("VANILLA_" + v.name());
    }

    /** The variant texture, or null for PALE (it is the original 1.20.1 wolf, so vanilla draws it). */
    @Nullable
    public static ResourceLocation texture(Wolf wolf) {
        if (isPale(wolf)) return null;
        String state = !wolf.isTame() && wolf.isAngry() ? "_angry" : "";
        ResourceLocation awake = new ResourceLocation(WolfwalkersMod.MODID,
                "textures/entity/wolf/vanilla/" + VARIANTS.get(wolf.getId()).id() + state + ".png");
        // angry wolves are never asleep, so only the calm texture has a "_sleep" twin
        return state.isEmpty() ? ClientWolfSleep.texture(wolf, awake) : awake;
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof Wolf wolf) VARIANTS.remove(wolf.getId());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        VARIANTS.clear();
    }
}
