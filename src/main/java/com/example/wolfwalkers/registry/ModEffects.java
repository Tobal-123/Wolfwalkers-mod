package com.example.wolfwalkers.registry;

import com.example.wolfwalkers.effect.WolfFuryEffect;
import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.effect.EvilEyeEffect;
import com.example.wolfwalkers.effect.PeaceEffect;
import com.example.wolfwalkers.effect.WolfFormEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, WolfwalkersMod.MODID);

    /** Marker effect: being in wolf form. Its amplifier encodes the chosen look (see WolfLook). */
    public static final RegistryObject<MobEffect> WOLF_FORM = EFFECTS.register("wolf_form", WolfFormEffect::new);

    /** Wolves will not pick you as a target while this lasts. */
    public static final RegistryObject<MobEffect> PEACE = EFFECTS.register("peace", PeaceEffect::new);

    /** "Mal de Ojo": the curse of a village that despises the player (red reputation bar full). */
    public static final RegistryObject<MobEffect> EVIL_EYE = EFFECTS.register("evil_eye", EvilEyeEffect::new);

    /** "Furia de lobos": a wolf community is hunting you (see village/WolfFury). */
    public static final RegistryObject<MobEffect> WOLF_FURY = EFFECTS.register("wolf_fury", WolfFuryEffect::new);

    public static boolean isWolf(LivingEntity entity) {
        return entity.hasEffect(WOLF_FORM.get());
    }

    public static boolean hasPeace(LivingEntity entity) {
        return entity.hasEffect(PEACE.get());
    }
}
