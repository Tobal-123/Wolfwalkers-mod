package com.example.wolfwalkers.tavern;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Suelo que marca una habitación de taberna (parece tablones de abeto y no se rompe en supervivencia). Bajo una cama la
 * convierte en cama de alquiler; bajo una puerta la convierte en puerta de habitación, con FACING hacia dentro.
 * Las camas y puertas del jugador no lo tienen, así que funcionan como siempre.
 */
public class TavernRoomFloorBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty FINE = BooleanProperty.create("fine");

    public TavernRoomFloorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FINE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FINE);
    }
}
