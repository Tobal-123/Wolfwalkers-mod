package com.example.wolfwalkers.registry;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.effect.WolfFormEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, WolfwalkersMod.MODID);

    /** Marker effect: being in wolf form. Effects sync to clients automatically, so no custom packets are needed. */
    public static final RegistryObject<MobEffect> WOLF_FORM = EFFECTS.register("wolf_form", WolfFormEffect::new);

    public static boolean isWolf(LivingEntity entity) {
        return entity.hasEffect(WOLF_FORM.get());
    }
}
