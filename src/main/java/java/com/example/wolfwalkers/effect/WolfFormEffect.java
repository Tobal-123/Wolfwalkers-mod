package com.example.wolfwalkers.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class WolfFormEffect extends MobEffect {
    public WolfFormEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x7FB6FF);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, "7a1c0e52-5f1f-4b6e-9a54-3c1d2f8a9b01",
                0.30D, AttributeModifier.Operation.MULTIPLY_TOTAL);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, "3e5b8f10-92a4-4c7d-8b6e-1f0a2d4c7e02",
                2.0D, AttributeModifier.Operation.ADDITION);
        addAttributeModifier(Attributes.ATTACK_SPEED, "c4d9a7e3-6b18-4f25-a0c1-8e7b5d3f9a03",
                0.15D, AttributeModifier.Operation.MULTIPLY_TOTAL);
        // +10 max health (5 hearts): a wolf survives a creeper blast
        addAttributeModifier(Attributes.MAX_HEALTH, "9b2d7c64-1e53-4a8f-b7d0-5c6e3a1f8d04",
                10.0D, AttributeModifier.Operation.ADDITION);
    }

    /** The amplifier only stores the look, so it must NOT scale the bonuses. */
    @Override
    public double getAttributeModifierValue(int amplifier, AttributeModifier modifier) {
        return modifier.getAmount();
    }

    /** Re-measure the hitbox when wolf form starts or ends. */
    @Override
    public void addAttributeModifiers(LivingEntity entity, AttributeMap attributes, int amplifier) {
        float ratio = entity.getHealth() / Math.max(1.0F, entity.getMaxHealth());
        super.addAttributeModifiers(entity, attributes, amplifier);
        keepHealthRatio(entity, ratio);
        entity.refreshDimensions();
    }

    @Override
    public void removeAttributeModifiers(LivingEntity entity, AttributeMap attributes, int amplifier) {
        float ratio = entity.getHealth() / Math.max(1.0F, entity.getMaxHealth());
        super.removeAttributeModifiers(entity, attributes, amplifier);
        keepHealthRatio(entity, ratio);
        entity.refreshDimensions();
    }

    /** Health scales with the new maximum (10/20 becomes 15/30 and back), so shifting can't be used to heal. */
    private static void keepHealthRatio(LivingEntity entity, float ratio) {
        if (!entity.level().isClientSide) {
            entity.setHealth(Math.max(1.0F, ratio * entity.getMaxHealth()));
        }
    }
}
