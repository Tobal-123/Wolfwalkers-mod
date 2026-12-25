package com.example.wolfwalkers.christmas;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.List;

/** Mesa donde se sirve comida: clic con un plato para ponerlo, con la mano vacía para recogerlo. */
public class TableBlock extends FestiveBlock {
    /** 0 = vacía; el resto, índice (+1) en {@link #dishes()}. */
    public static final IntegerProperty DISH = IntegerProperty.create("dish", 0, 8);

    public TableBlock(Properties properties) {
        super(properties, Kind.FLOOR, new double[]{0, 0, 0, 16, 16, 16}, 0);
    }

    private static List<Item> dishes() {
        return List.of(ChristmasContent.OAT_BREAD.get(), ChristmasContent.BARLEY_BREAD.get(),
                ChristmasContent.ROAST_GOOSE.get(), ChristmasContent.MEAT_PIE.get(), ChristmasContent.DRIED_FRUIT.get(),
                ChristmasContent.WALNUT.get(), ChristmasContent.HAZELNUT.get(), Items.APPLE);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        int dish = state.getValue(DISH);
        int offered = dishes().indexOf(held.getItem()) + 1;
        if (dish == 0 && offered > 0 && level.getBlockState(pos.above()).isAir()) {
            if (!level.isClientSide) {
                level.setBlock(pos, state.setValue(DISH, offered), Block.UPDATE_ALL);
                if (!player.getAbilities().instabuild) held.shrink(1);
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.7F, 1.4F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (dish > 0 && held.isEmpty()) {
            if (!level.isClientSide) {
                level.setBlock(pos, state.setValue(DISH, 0), Block.UPDATE_ALL);
                ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(dishes().get(dish - 1)));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && state.getValue(DISH) > 0) {
            Block.popResource(level, pos, new ItemStack(dishes().get(state.getValue(DISH) - 1)));
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(DISH);
    }
}
