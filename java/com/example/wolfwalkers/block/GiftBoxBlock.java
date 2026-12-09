package com.example.wolfwalkers.block;

import com.example.wolfwalkers.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A wrapped present. Right-click to open it: it vanishes and pops out a few small treats.
 * Breaking it by hand (or with a tool) drops the box itself, so it can be carried and placed elsewhere.
 * The contents are deliberately cheap (no emeralds, no gear) so a gift can never be farmed for value.
 */
public class GiftBoxBlock extends Block {
    public GiftBoxBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        ServerLevel server = (ServerLevel) level;
        RandomSource random = level.getRandom();

        // Always: candy canes. Usually: a gingerbread wolf. Sometimes: a small extra.
        popResource(level, pos, new ItemStack(ModItems.CANDY_CANE.get(), 2 + random.nextInt(3)));
        if (random.nextFloat() < 0.7F) {
            popResource(level, pos, new ItemStack(ModItems.GINGERBREAD_WOLF.get(), 1 + random.nextInt(2)));
        }
        float roll = random.nextFloat();
        if (roll < 0.25F) {
            popResource(level, pos, new ItemStack(Items.SWEET_BERRIES, 3 + random.nextInt(4)));
        } else if (roll < 0.45F) {
            popResource(level, pos, new ItemStack(Items.BONE, 2 + random.nextInt(3)));
        } else if (roll < 0.60F) {
            popResource(level, pos, new ItemStack(Items.GOLD_NUGGET, 2 + random.nextInt(4)));
        } else if (roll < 0.72F) {
            popResource(level, pos, new ItemStack(ModItems.SPIRIT_BLOOM.get()));
        } else if (roll < 0.80F) {
            popResource(level, pos, new ItemStack(ModItems.HEALING_SALVE.get()));
        }

        // Sometimes a small decoration or a loaf of pan de pascua (cheap on purpose, like the rest).
        if (random.nextFloat() < 0.4F) {
            Item[] extras = {ModItems.WOODEN_HORSE.get(), ModItems.WOODEN_TRAIN.get(), ModItems.WOODEN_BLOCKS.get(),
                    ModItems.BAUBLE_RED.get(), ModItems.BAUBLE_GOLD.get(), ModItems.BAUBLE_BLUE.get(), ModItems.PAN_DE_PASCUA.get()};
            popResource(level, pos, new ItemStack(extras[random.nextInt(extras.length)]));
        }

        server.sendParticles(ParticleTypes.FIREWORK, pos.getX() + 0.5D, pos.getY() + 0.6D, pos.getZ() + 0.5D,
                18, 0.3D, 0.3D, 0.3D, 0.05D);
        server.sendParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D,
                14, 0.4D, 0.3D, 0.4D, 0.02D);
        server.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.8F, 1.4F);
        server.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.2F);
        level.removeBlock(pos, false);
        return InteractionResult.CONSUME;
    }
}
