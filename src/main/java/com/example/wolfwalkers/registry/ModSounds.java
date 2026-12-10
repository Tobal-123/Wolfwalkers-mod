package com.example.wolfwalkers.registry;

import com.example.wolfwalkers.WolfwalkersMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Sound events for the ambient music discs. The audio files live in assets/wolfwalkers/sounds/records/. */
public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, WolfwalkersMod.MODID);

    public static final RegistryObject<SoundEvent> DISC_STONES_BENEATH_THE_BROOK = register("music_disc.stones_beneath_the_brook");
    public static final RegistryObject<SoundEvent> DISC_TALES_BY_THE_HEARTH = register("music_disc.tales_by_the_hearth");
    public static final RegistryObject<SoundEvent> DISC_BREATH_OF_THE_ANCIENT_GROVE = register("music_disc.breath_of_the_ancient_grove");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name,
                () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(WolfwalkersMod.MODID, name)));
    }
}
