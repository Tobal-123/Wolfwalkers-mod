package com.example.wolfwalkers.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An invisible, intangible slot baked into the Wild Village. In December {@link com.example.wolfwalkers.event.FestiveDecorEvents}
 * swaps it for a Christmas decoration (nativity scene, tree, door tree, door garland, house interior); the rest of the year it simply sits there unseen.
 * "facing" is rotated together with the village, so the decoration always matches how the village was generated.
 */
public class FestiveMarkerBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Kind> KIND = EnumProperty.create("kind", Kind.class);

    public enum Kind implements StringRepresentable {
        // Plaza templates are written looking SOUTH; the house templates (door at the north) are written looking NORTH.
        NATIVITY("nativity", Direction.SOUTH), TREE("tree", Direction.SOUTH), DOOR_TREE("door_tree", Direction.SOUTH),
        DOOR_GARLAND("door_garland", Direction.NORTH),
        HOUSE_FORAGER("house_forager", Direction.NORTH), HOUSE_SHAMAN("house_shaman", Direction.NORTH),
        HOUSE_HUNTER("house_hunter", Direction.NORTH), HOUSE_WOODSMAN("house_woodsman", Direction.NORTH),
        HOUSE_SHEPHERD("house_shepherd", Direction.NORTH), HOUSE_HERMIT("house_hermit", Direction.NORTH);

        private final String name;
        private final Direction base;
        Kind(String name, Direction base) { this.name = name; this.base = base; }
        @Override public String getSerializedName() { return name; }
        /** The direction the template looks at when it is placed without rotation. */
        public Direction base() { return base; }
    }

    public FestiveMarkerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(KIND, Kind.NATIVITY));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, KIND);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @SuppressWarnings("deprecation")
    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @SuppressWarnings("deprecation")
    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
