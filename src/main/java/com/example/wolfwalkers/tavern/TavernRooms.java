package com.example.wolfwalkers.tavern;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.registry.ModBlocks;
import com.example.wolfwalkers.util.Lang;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSetSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * El alojamiento: puertas y camas de habitación (las que están sobre {@link TavernRoomFloorBlock}) solo sirven a quien
 * paga con una llave, el alquiler dura una noche y dormir ahí no cambia el punto de aparición.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class TavernRooms {
    private static final int ROOM_LIMIT = 80;

    private TavernRooms() { }

    // ---------------------------------------------------------------- qué es una habitación

    @Nullable
    private static BlockState floor(BlockGetter level, BlockPos under) {
        BlockState state = level.getBlockState(under);
        return state.is(ModBlocks.TAVERN_ROOM_FLOOR.get()) ? state : null;
    }

    /** La cabecera de la cama de alquiler a la que pertenece este bloque, o null. */
    @Nullable
    private static BlockPos roomBed(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BedBlock)) return null;
        BlockPos head = state.getValue(BedBlock.PART) == BedPart.HEAD ? pos : pos.relative(state.getValue(BedBlock.FACING));
        return floor(level, head.below()) != null ? head : null;
    }

    /** La mitad inferior de la puerta de habitación a la que pertenece este bloque, o null. */
    @Nullable
    private static BlockPos roomDoor(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof DoorBlock)) return null;
        BlockPos lower = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        return floor(level, lower.below()) != null ? lower : null;
    }

    /** Las camas que hay detrás de una puerta: recorre la habitación sin atravesar paredes ni otras puertas. */
    private static List<BlockPos> bedsBehind(Level level, BlockPos door, Direction inward) {
        List<BlockPos> beds = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(door);
        queue.add(door.relative(inward));
        seen.add(door.relative(inward));
        while (!queue.isEmpty() && seen.size() < ROOM_LIMIT) {
            BlockPos p = queue.poll();
            BlockState state = level.getBlockState(p);
            boolean bed = state.getBlock() instanceof BedBlock;
            if (bed && state.getValue(BedBlock.PART) == BedPart.HEAD && floor(level, p.below()) != null) beds.add(p);
            if (!bed && !(state.getBlock() instanceof CarpetBlock) && !state.getCollisionShape(level, p).isEmpty()) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos next = p.relative(d);
                if (seen.add(next) && !(level.getBlockState(next).getBlock() instanceof DoorBlock)) queue.add(next);
            }
        }
        return beds;
    }

    // ---------------------------------------------------------------- pagar y entrar

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        if (player.isSpectator() || player.isCreative()) return;
        // agachado y con algo en la mano, vanilla no usa el bloque
        if (player.isSecondaryUseActive() && !(player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty())) return;

        BlockPos door = roomDoor(level, event.getPos());
        BlockPos bed = door == null ? roomBed(level, event.getPos()) : null;
        if (door == null && bed == null) return;

        if (door != null) {
            // la puerta la mueve siempre el servidor: el cliente no debe adelantarse
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
        if (event.getHand() != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer guest)) {
            if (!level.isClientSide) {                        // la segunda mano tampoco entra sin pagar
                event.setCancellationResult(InteractionResult.FAIL);
                event.setCanceled(true);
            }
            return;
        }
        ServerLevel server = guest.serverLevel();
        if (door != null) {
            useDoor(server, guest, door);
        } else if (!access(server, guest, List.of(bed), floor(server, bed.below()))) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    private static void useDoor(ServerLevel level, ServerPlayer player, BlockPos door) {
        BlockState state = level.getBlockState(door);
        BlockState marker = floor(level, door.below());
        if (marker == null || !(state.getBlock() instanceof DoorBlock block)) return;
        Direction inward = marker.getValue(TavernRoomFloorBlock.FACING);
        boolean inside = (player.getX() - door.getX() - 0.5D) * inward.getStepX()
                + (player.getZ() - door.getZ() - 0.5D) * inward.getStepZ() > 0.0D;
        // desde dentro siempre se puede salir, aunque el alquiler haya terminado
        if (inside || access(level, player, bedsBehind(level, door, inward), marker)) {
            block.setOpen(null, level, state, door, !state.getValue(DoorBlock.OPEN));
        }
    }

    /** ¿Puede usar alguna de estas camas? Si lleva una llave de la categoría, alquila la primera libre. */
    private static boolean access(ServerLevel level, ServerPlayer player, List<BlockPos> beds, BlockState marker) {
        TavernRentals rentals = TavernRentals.of(level);
        for (BlockPos bed : beds) {
            if (rentals.isRentedBy(level, bed, player.getUUID())) return true;
        }
        BlockPos free = beds.stream().filter(b -> rentals.isFree(level, b)).findFirst().orElse(null);
        if (free == null) {
            tell(player, "message.wolfwalkers.tavern.taken");
            return false;
        }
        boolean fine = marker.getValue(TavernRoomFloorBlock.FINE);
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = player.getItemInHand(hand);
            if (held.getItem() instanceof TavernKeyItem key && key.fine() == fine) {
                held.shrink(1);
                rentals.rent(level, free, player.getUUID());
                tell(player, "message.wolfwalkers.tavern.rented");
                return true;
            }
        }
        tell(player, fine ? "message.wolfwalkers.tavern.need_fine_key" : "message.wolfwalkers.tavern.need_key");
        return false;
    }

    private static void tell(ServerPlayer player, String key) {
        player.displayClientMessage(Lang.tr(key), true);
    }

    // ---------------------------------------------------------------- descansar

    /** Dormir en una cama de alquiler no cambia el punto de aparición (un /spawnpoint forzado sí). */
    @SubscribeEvent
    public static void onSetSpawn(PlayerSetSpawnEvent event) {
        if (event.isForced() || event.getNewSpawn() == null || !(event.getEntity() instanceof ServerPlayer player)) return;
        ServerLevel level = player.server.getLevel(event.getSpawnLevel());
        if (level != null && roomBed(level, event.getNewSpawn()) != null) event.setCanceled(true);
    }

    /** Al amanecer termina el alquiler; la habitación superior deja además un buen descanso. */
    @SubscribeEvent
    public static void onWakeUp(PlayerWakeUpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isSleepingLongEnough()
                || player.serverLevel().getDayTime() % 24_000L >= 1_000L) return;
        ServerLevel level = player.serverLevel();
        BlockPos bed = player.getSleepingPos().map(p -> roomBed(level, p)).orElse(null);
        if (bed == null) return;
        TavernRentals.of(level).end(bed, player.getUUID());
        BlockState marker = floor(level, bed.below());
        if (marker != null && marker.getValue(TavernRoomFloorBlock.FINE)) {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 6_000, 0));
            tell(player, "message.wolfwalkers.tavern.rested");
        }
    }

    // ---------------------------------------------------------------- que no se lleven la habitación

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer().isCreative()) return;
        if (roomBed(event.getLevel(), event.getPos()) != null || roomDoor(event.getLevel(), event.getPos()) != null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        event.getAffectedBlocks().removeIf(p -> roomBed(event.getLevel(), p) != null || roomDoor(event.getLevel(), p) != null);
    }
}
