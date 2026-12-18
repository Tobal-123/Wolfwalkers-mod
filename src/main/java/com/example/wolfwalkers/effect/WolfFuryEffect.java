package com.example.wolfwalkers.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** "Furia de lobos": marker of a wolf community that is after you. The rules live in village/WolfFury. */
public class WolfFuryEffect extends MobEffect {
    public WolfFuryEffect() {
        super(MobEffectCategory.HARMFUL, 0xC8201E);
    }
}
