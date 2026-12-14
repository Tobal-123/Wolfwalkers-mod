package com.example.wolfwalkers.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * How a wolfwalker villager goes through a wooden door. It replaces vanilla's {@code OpenDoorGoal}, which opens the door
 * when you bump into it, shuts it again exactly one second later whether you got through or not, and knows nothing about
 * anybody else: two walkers meeting at a door would slam it in each other's faces, over and over.
 *
 * THE RULES
 *  - It opens a door only when the path it is walking really goes through it (one of the next two steps) and it is
 *    already at the door, never because it happens to be near. A door that is already open is left alone: nothing to do.
 *  - It stays with the door until it is clear of it on the other side (not for a fixed time), and if somebody shut it
 *    in its face it opens it again (twice at most).
 *  - It closes the door behind it, a moment later, but ONLY a door it opened itself (one a player left open stays open),
 *    only if nobody is standing in the doorway and none of its neighbours is about to walk through it (they would just
 *    have to open it again): it waits for them, up to five seconds, and then it is their turn to look after the door.
 *  - A walker in a fight does not tidy up. One that gave up on a door (the path changed, or it was held up too long)
 *    waits three seconds before trying that again, so nothing flaps.
 *
 * It uses no movement flags, so it never competes with the other goals: it only looks after the door while they walk.
 * Nothing here changes where the villager is going: the routines, the home area and the fights stay as they were.
 */
public class NpcDoorGoal extends Goal {
    /** How close the villager must be to a door (blocks) before it opens it. */
    private static final double REACH_SQ = 1.8D * 1.8D;
    /** Distance past the middle of the door at which the villager counts as through it (the door block is 0.5 each side). */
    private static final double CLEAR = 0.9D;
    private static final int CLOSE_DELAY = 6;          // ticks after getting through before the first look back
    private static final int LINGER_MAX = 100;         // ticks it will wait for neighbours before leaving the door to them
    private static final int GIVE_UP = 140;            // ticks of being held up at a door before it tries something else
    private static final int RETRY_PAUSE = 60;         // ticks before it tries a door it gave up on
    private static final int MAX_REOPENS = 2;

    private final Mob mob;
    @Nullable
    private BlockPos door;          // the LOWER half of the door
    private boolean weOpened;
    private boolean passed;
    private boolean done;
    private int ticks;
    private int passedAt;
    private int side;               // which side of the door it came from: +1 or -1 along the way through
    private int reopens;
    private int retryAt;

    public NpcDoorGoal(Mob mob) {
        this.mob = mob;
    }

    /** Needed by {@link #tick}'s counters: they count real ticks, not every second one. */
    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    // ---------------------------------------------------------------- starting
    @Override
    public boolean canUse() {
        if (!(this.mob.getNavigation() instanceof GroundPathNavigation) || this.mob.tickCount < this.retryAt) return false;
        Path path = this.mob.getNavigation().getPath();
        if (path == null || path.isDone()) return false;
        Level level = this.mob.level();
        int end = Math.min(path.getNodeCount(), path.getNextNodeIndex() + 2);
        for (int i = path.getNextNodeIndex(); i < end; i++) {
            BlockPos found = doorOnNode(level, path.getNode(i));
            if (found == null || isOpen(level.getBlockState(found)) || this.horizontalDistanceSqr(found) > REACH_SQ) continue;
            this.door = found;
            return true;
        }
        return false;
    }

    @Override
    public void start() {
        Level level = this.mob.level();
        BlockState state = level.getBlockState(this.door);
        this.passed = false;
        this.done = false;
        this.ticks = 0;
        this.reopens = 0;
        this.side = this.offset(state) >= 0.0D ? 1 : -1;
        this.weOpened = !isOpen(state);
        this.open(state, true);
    }

    @Override
    public boolean canContinueToUse() {
        return !this.done && this.door != null;
    }

    // ---------------------------------------------------------------- going through, and closing behind
    @Override
    public void tick() {
        this.ticks++;
        BlockState state = this.mob.level().getBlockState(this.door);
        if (!(state.getBlock() instanceof DoorBlock)) {          // the door was broken or removed
            this.done = true;
            return;
        }
        if (!this.passed) {
            if (this.offset(state) * this.side < -CLEAR) {
                this.passed = true;
                this.passedAt = this.ticks;
            } else if (this.ticks > GIVE_UP || this.horizontalDistanceSqr(this.door) > 9.0D) {
                this.finish();                                    // it went another way, or it is not getting through
            } else if (!isOpen(state) && this.reopens < MAX_REOPENS) {
                this.reopens++;                                   // somebody shut it in its face
                this.weOpened = true;
                this.open(state, true);
            }
            return;
        }
        int since = this.ticks - this.passedAt;
        if (since < CLOSE_DELAY || since % 5 != 0) return;
        if (since < LINGER_MAX && (this.occupied() || this.approaching())) return;   // not while someone needs it
        this.finish();
    }

    @Override
    public void stop() {
        if (!this.done) this.finish();
        this.door = null;
        this.weOpened = false;
    }

    /** Ends the goal; closes the door if this villager opened it and it is not in anybody's way. */
    private void finish() {
        this.done = true;
        if (this.door == null) return;
        if (!this.passed) this.retryAt = this.mob.tickCount + RETRY_PAUSE;
        if (!this.weOpened || this.mob.getTarget() != null) return;       // not ours, or in a fight: leave it as it is
        BlockState state = this.mob.level().getBlockState(this.door);
        if (isOpen(state) && !this.occupied()) this.open(state, false);
    }

    private void open(BlockState state, boolean open) {
        if (state.getBlock() instanceof DoorBlock block) {
            block.setOpen(this.mob, this.mob.level(), state, this.door, open);
        }
    }

    // ---------------------------------------------------------------- who is at the door
    /** Is anybody standing in the doorway (or about to be crushed by the door)? */
    private boolean occupied() {
        AABB box = new AABB(this.door).expandTowards(0.0D, 1.0D, 0.0D).inflate(0.7D, 0.0D, 0.7D);
        return !this.mob.level().getEntitiesOfClass(LivingEntity.class, box, e -> e != this.mob && e.isAlive()).isEmpty();
    }

    /** Is any other walker close by whose path goes through this door in its next steps? */
    private boolean approaching() {
        AABB near = new AABB(this.door).inflate(5.0D, 2.0D, 5.0D);
        for (Mob other : this.mob.level().getEntitiesOfClass(Mob.class, near, m -> m != this.mob && m.isAlive())) {
            Path path = other.getNavigation().getPath();
            if (path == null || path.isDone()) continue;
            int end = Math.min(path.getNodeCount(), path.getNextNodeIndex() + 3);
            for (int i = path.getNextNodeIndex(); i < end; i++) {
                Node node = path.getNode(i);
                if (node.x == this.door.getX() && node.z == this.door.getZ() && Math.abs(node.y - this.door.getY()) <= 1) {
                    return true;
                }
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- geometry
    /** How far the villager is from the middle of the door, along the direction one walks through it (negative = other side). */
    private double offset(BlockState state) {
        Direction.Axis axis = state.getValue(DoorBlock.FACING).getAxis();    // a closed door is thin along its facing axis
        return axis == Direction.Axis.X ? this.mob.getX() - (this.door.getX() + 0.5D)
                : this.mob.getZ() - (this.door.getZ() + 0.5D);
    }

    private double horizontalDistanceSqr(BlockPos pos) {
        double dx = this.mob.getX() - (pos.getX() + 0.5D), dz = this.mob.getZ() - (pos.getZ() + 0.5D);
        return dx * dx + dz * dz;
    }

    private static boolean isOpen(BlockState state) {
        return state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.OPEN);
    }

    /** The lower half of the wooden door at this position, or null (iron doors need redstone; unloaded chunks are never loaded for this). */
    @Nullable
    static BlockPos woodenDoor(Level level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return null;
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof DoorBlock) || !state.is(BlockTags.WOODEN_DOORS)) return null;
        return state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
    }

    @Nullable
    private static BlockPos doorOnNode(Level level, Node node) {
        BlockPos pos = new BlockPos(node.x, node.y, node.z);
        BlockPos found = woodenDoor(level, pos);
        return found != null ? found : woodenDoor(level, pos.above());
    }

    /**
     * Would walking in a straight line from one point to the other cross a wooden door (open or shut)? A cheap look at
     * the blocks in between, no pathfinding, used to decide whether a walk is "a trip through a door".
     */
    static boolean doorBetween(Level level, Vec3 from, Vec3 to) {
        int steps = Math.max(1, (int) Math.ceil(from.distanceTo(to) / 0.5D));
        BlockPos last = null;
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            BlockPos pos = BlockPos.containing(from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t + 0.2D,
                    from.z + (to.z - from.z) * t);
            if (pos.equals(last)) continue;
            last = pos;
            if (woodenDoor(level, pos) != null || woodenDoor(level, pos.above()) != null) return true;
        }
        return false;
    }
}
