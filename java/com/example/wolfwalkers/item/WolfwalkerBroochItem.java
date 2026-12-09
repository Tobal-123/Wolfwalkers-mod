package com.example.wolfwalkers.item;

import com.example.wolfwalkers.registry.ModEffects;
import com.example.wolfwalkers.util.Season;
import com.example.wolfwalkers.util.WolfLook;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Right-click: shift into / out of wolf form.
 * Sneak + right-click while in wolf form: howl (rally your wolves, frighten nearby monsters).
 */
public class WolfwalkerBroochItem extends Item {
    private static final int TOGGLE_COOLDOWN = 40;
    private static final int HOWL_COOLDOWN = 600;

    public WolfwalkerBroochItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        ServerLevel server = (ServerLevel) level;
        boolean isWolf = ModEffects.isWolf(player);

        if (isWolf && player.isShiftKeyDown()) {
            howl(server, player);
            player.getCooldowns().addCooldown(this, HOWL_COOLDOWN);
        } else {
            if (isWolf) {
                player.removeEffect(ModEffects.WOLF_FORM.get());
                player.displayClientMessage(Component.translatable("message.wolfwalkers.human"), true);
            } else {
                player.addEffect(new MobEffectInstance(ModEffects.WOLF_FORM.get(),
                        MobEffectInstance.INFINITE_DURATION, WolfLook.amplifier(player), false, false, true));
                player.displayClientMessage(Component.translatable("message.wolfwalkers.wolf"), true);
            }
            server.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.8, player.getZ(),
                    40, 0.5, 0.6, 0.5, 0.05);
            server.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 1.5F, 0.7F);
            player.getCooldowns().addCooldown(this, TOGGLE_COOLDOWN);
        }
        return InteractionResultHolder.consume(stack);
    }

    private void howl(ServerLevel level, Player player) {
        level.playSound(null, player.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.PLAYERS, 3.0F, 0.9F);
        if (Season.isChristmas()) {   // Christmas edition: sleigh bells answer the howl
            level.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.2F, 1.5F);
            level.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1.0D, player.getZ(),
                    30, 0.8D, 0.5D, 0.8D, 0.03D);
        }

        List<Wolf> pack = level.getEntitiesOfClass(Wolf.class, player.getBoundingBox().inflate(24),
                w -> w.isAlive() && w.isOwnedBy(player));
        for (Wolf wolf : pack) {
            wolf.setOrderedToSit(false);
            if (wolf.distanceToSqr(player) > 36.0D) {
                wolf.moveTo(player.getX(), player.getY(), player.getZ());
                wolf.getNavigation().stop();
            }
            wolf.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1));
            wolf.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1));
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, wolf.getX(), wolf.getY() + 0.7, wolf.getZ(),
                    8, 0.3, 0.3, 0.3, 0.02);
        }

        for (Monster monster : level.getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(8))) {
            monster.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
        }
        player.displayClientMessage(Component.translatable("message.wolfwalkers.howl", pack.size()), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.wolfwalkers.brooch.1"));
        tooltip.add(Component.translatable("tooltip.wolfwalkers.brooch.2"));
        tooltip.add(Component.translatable("tooltip.wolfwalkers.brooch.3"));
    }
}
