package com.example.wolfwalkers.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * "Mal de Ojo" (evil eye): the curse of a village that despises you. It is applied for as long as the red reputation bar
 * is full while you are in that village (see village/ReputationEvents) and fades a few seconds after you leave or earn
 * some forgiveness. Bad luck (loot and fishing) and a slightly heavier step: you are not welcome here.
 */
public class EvilEyeEffect extends MobEffect {
    public EvilEyeEffect() {
        super(MobEffectCategory.HARMFUL, 0x5A1A3A);
        addAttributeModifier(Attributes.LUCK, "7b6d9a52-3c1e-4b8f-9a47-2e5d1c0f8a31", -2.0D,
                AttributeModifier.Operation.ADDITION);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, "c4a0e1d8-52f7-4e3b-8d19-6a7b3f2e9c05", -0.10D,
                AttributeModifier.Operation.MULTIPLY_TOTAL);
    }
}
