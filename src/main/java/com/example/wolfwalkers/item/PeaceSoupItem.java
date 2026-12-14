package com.example.wolfwalkers.item;

import com.example.wolfwalkers.util.Lang;
import com.example.wolfwalkers.registry.ModEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Calms every angry wolf nearby and keeps wolves from targeting you for 5 minutes. */
public class PeaceSoupItem extends Item {
    public PeaceSoupItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide) {
            entity.addEffect(new MobEffectInstance(ModEffects.PEACE.get(), 6000, 0));
            for (Wolf wolf : level.getEntitiesOfClass(Wolf.class, entity.getBoundingBox().inflate(24.0D))) {
                wolf.stopBeingAngry();
                ((ServerLevel) level).sendParticles(ParticleTypes.HEART, wolf.getX(), wolf.getY() + 0.9D,
                        wolf.getZ(), 4, 0.3D, 0.3D, 0.3D, 0.02D);
            }
        }
        if (entity instanceof Player player && player.getAbilities().instabuild) {
            return result;
        }
        return result.isEmpty() ? new ItemStack(Items.BOWL) : result;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Lang.tr("tooltip.wolfwalkers.soup"));
    }
}
