package com.example.wolfwalkers.christmas;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Una sola clase para todas las decoraciones orientables: colgadas (necesitan pared) o apoyadas (necesitan suelo), con
 * llama opcional y, en las piedras antiguas, un relato al tocarlas.
 */
public class FestiveBlock extends HorizontalDirectionalBlock {
    public enum Kind { WALL, FLOOR, FLAME, STONE }

    public static final int TALES = 5;

    private final Kind kind;
    private final VoxelShape[] shapes = new VoxelShape[4];
    private final double flameY;

    /** @param box caja mirando al norte, en píxeles; @param flameY altura de la llama (solo FLAME) */
    public FestiveBlock(Properties properties, Kind kind, double[] box, double flameY) {
        super(properties);
        this.kind = kind;
        this.flameY = flameY;
        double x1 = box[0], y1 = box[1], z1 = box[2], x2 = box[3], y2 = box[4], z2 = box[5];
        for (Direction d : Direction.Plane.HORIZONTAL) {
            shapes[d.get2DDataValue()] = switch (d) {
                case SOUTH -> Block.box(16 - x2, y1, 16 - z2, 16 - x1, y2, 16 - z1);
                case EAST -> Block.box(16 - z2, y1, x1, 16 - z1, y2, x2);
                case WEST -> Block.box(z1, y1, 16 - x2, z2, y2, 16 - x1);
                default -> Block.box(x1, y1, z1, x2, y2, z2);
            };
        }
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        if (kind == Kind.WALL && context.getClickedFace().getAxis().isHorizontal()) facing = context.getClickedFace();
        BlockState state = defaultBlockState().setValue(FACING, facing);
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (kind == Kind.WALL) {
            Direction facing = state.getValue(FACING);
            BlockState behind = level.getBlockState(pos.relative(facing.getOpposite()));
            // las puertas no llenan el bloque: la corona también cuelga de ellas
            return behind.isSolid() || behind.getBlock() instanceof net.minecraft.world.level.block.DoorBlock;
        }
        return canSupportCenter(level, pos.below(), Direction.UP) || !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty();
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
                                  BlockPos pos, BlockPos neighbourPos) {
        return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (kind != Kind.FLAME) return;
        double x = pos.getX() + 0.5D, y = pos.getY() + flameY / 16.0D, z = pos.getZ() + 0.5D;
        level.addParticle(ParticleTypes.SMALL_FLAME, x, y, z, 0.0D, 0.0D, 0.0D);
        if (random.nextInt(8) == 0) level.addParticle(ParticleTypes.SMOKE, x, y + 0.1D, z, 0.0D, 0.0D, 0.0D);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (kind != Kind.STONE) return InteractionResult.PASS;
        if (!level.isClientSide) {
            player.sendSystemMessage(Component.translatable("christmas.wolfwalkers.tale." + level.random.nextInt(TALES)));
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 0.7F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }
}
