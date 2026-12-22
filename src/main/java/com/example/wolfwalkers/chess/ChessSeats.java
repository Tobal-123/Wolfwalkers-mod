package com.example.wolfwalkers.chess;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.network.ChessSeatPacket;
import com.example.wolfwalkers.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * El rival de un desafío se sienta frente al tablero y no hace otra cosa hasta que la partida acaba.
 *
 * Camina hasta el asiento (taburete, losa o suelo junto al tablero), se sienta, se queda quieto y al final se levanta.
 * Todo vive en memoria: lo único que se le pone a la entidad es un modificador de velocidad transitorio (no se guarda),
 * así que un cierre inesperado nunca deja a un NPC sentado para siempre.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class ChessSeats {
    /** Duración de las animaciones de sentarse y levantarse (la misma en el cliente). */
    public static final int ANIM_TICKS = 12;
    private static final int WALK_LIMIT = 160;
    private static final double DANGER_RANGE = 8.0D;
    private static final UUID STILL_ID = UUID.fromString("a7d41c92-5e0b-4f3a-9b66-2c81d4e7f105");
    /** Solo para NPC sin IA (taberna): dónde estaban, para devolverlos aunque el juego se cierre a media partida. */
    private static final String HOME_TAG = "WwChessHome";

    private enum Phase { WALKING, SEATED, RISING }

    private static final class Seat {
        UUID player;
        ResourceKey<Level> dimension;
        BlockPos board;
        Vec3 spot;
        Phase phase = Phase.WALKING;
        int ticks;
    }

    private static final Map<UUID, Seat> SEATS = new HashMap<>();

    private ChessSeats() { }

    // ---------------------------------------------------------------- api

    public static boolean isSeated(Entity npc) {
        return SEATS.containsKey(npc.getUUID());
    }

    /** ¿Sigue jugando? (mientras se levanta, al terminar, ya se puede hablar con él) */
    public static boolean isBusy(Entity npc) {
        Seat seat = SEATS.get(npc.getUUID());
        return seat != null && seat.phase != Phase.RISING;
    }

    /** ¿Está este NPC jugando con otro jugador? */
    public static boolean playingWithOther(Entity npc, ServerPlayer player) {
        Seat seat = SEATS.get(npc.getUUID());
        return seat != null && seat.phase != Phase.RISING && !seat.player.equals(player.getUUID());
    }

    /** Sienta (o mantiene sentado) al rival del desafío que hay en este tablero. */
    static void sit(ServerLevel level, ChessBoardBlockEntity board) {
        UUID npcId = board.opponentId();
        UUID playerId = board.challenger();
        if (npcId == null || playerId == null || !(level.getEntity(npcId) instanceof AbstractVillager npc) || !npc.isAlive()) return;
        Seat old = SEATS.get(npcId);
        if (old != null && old.board.equals(board.getBlockPos()) && old.dimension == level.dimension() && old.phase != Phase.RISING) {
            old.player = playerId;
            return;                                   // revancha: sigue en su sitio, sin repetir la animación
        }
        if (old != null) {
            finish(npc, old);
            SEATS.remove(npcId);
            // cambió de tablero: el anterior deja de estar reservado para él
            if (!old.board.equals(board.getBlockPos()) && level.hasChunkAt(old.board)
                    && level.getBlockEntity(old.board) instanceof ChessBoardBlockEntity previous
                    && npcId.equals(previous.opponentId())) previous.endChallenge();
        }
        Seat seat = new Seat();
        seat.player = playerId;
        seat.dimension = level.dimension();
        seat.board = board.getBlockPos().immutable();
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(playerId);
        Vec3 spot = findSpot(level, seat.board, player);
        seat.spot = spot != null ? spot : npc.position();
        if (npc.isNoAi() && !npc.getPersistentData().contains(HOME_TAG)) {
            CompoundTag home = new CompoundTag();
            home.putDouble("X", npc.getX());
            home.putDouble("Y", npc.getY());
            home.putDouble("Z", npc.getZ());
            npc.getPersistentData().put(HOME_TAG, home);
        }
        if (npc.isSleeping()) npc.stopSleeping();
        SEATS.put(npcId, seat);
    }

    // ---------------------------------------------------------------- el asiento

    @Nullable
    private static Vec3 findSpot(ServerLevel level, BlockPos board, @Nullable ServerPlayer player) {
        Vec3 best = null;
        double bestScore = -Double.MAX_VALUE;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            // tablero sobre una mesa: los asientos están un bloque más abajo; tablero en el suelo: al mismo nivel
            for (BlockPos p : new BlockPos[]{board.below().relative(d), board.relative(d)}) {
                if (!level.hasChunkAt(p) || (player != null && player.blockPosition().equals(p))) continue;
                BlockState state = level.getBlockState(p);
                boolean stool = (state.getBlock() instanceof StairBlock && state.getValue(StairBlock.HALF) == Half.BOTTOM)
                        || (state.getBlock() instanceof SlabBlock && state.getValue(SlabBlock.TYPE) == SlabType.BOTTOM);
                boolean floor = state.getCollisionShape(level, p).isEmpty() && state.getFluidState().isEmpty()
                        && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP);
                if (!stool && !floor) continue;
                if (!level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) continue;
                Vec3 spot = new Vec3(p.getX() + 0.5D, p.getY() + (stool ? 0.5D : 0.0D), p.getZ() + 0.5D);
                if (SEATS.values().stream().anyMatch(s -> s.dimension == level.dimension() && s.phase != Phase.RISING
                        && s.spot.distanceToSqr(spot) < 0.25D)) continue;
                // primero los taburetes; entre iguales, el lado opuesto al jugador
                double score = (stool ? 10_000.0D : 0.0D) + (player == null ? 0.0D : player.position().distanceToSqr(spot));
                if (score > bestScore) {
                    bestScore = score;
                    best = spot;
                }
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- tick

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || SEATS.isEmpty()) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        for (Map.Entry<UUID, Seat> entry : new ArrayList<>(SEATS.entrySet())) {
            Seat seat = entry.getValue();
            ServerLevel level = server.getLevel(seat.dimension);
            if (level == null || !(level.getEntity(entry.getKey()) instanceof AbstractVillager npc) || !npc.isAlive()) {
                SEATS.remove(entry.getKey());
                continue;
            }
            seat.ticks++;
            if (seat.phase == Phase.RISING) {
                hold(npc, seat);
                if (seat.ticks >= ANIM_TICKS) {
                    finish(npc, seat);
                    SEATS.remove(entry.getKey());
                }
                continue;
            }
            if (!(level.hasChunkAt(seat.board) && level.getBlockEntity(seat.board) instanceof ChessBoardBlockEntity board
                    && board.isPlayingAgainst(entry.getKey()))) {
                standUp(npc, seat);                   // jaque mate, tablas, rendición, fin del desafío o tablero roto
                continue;
            }
            if (inDanger(level, npc)) {
                interrupt(npc);
                continue;
            }
            if (seat.phase == Phase.SEATED) {
                hold(npc, seat);
            } else if (npc.isNoAi() || seat.ticks >= WALK_LIMIT || npc.position().distanceToSqr(seat.spot) < 0.6D) {
                seat.phase = Phase.SEATED;
                seat.ticks = 0;
                npc.teleportTo(seat.spot.x, seat.spot.y, seat.spot.z);
                AttributeInstance speed = npc.getAttribute(Attributes.MOVEMENT_SPEED);
                if (speed != null && speed.getModifier(STILL_ID) == null) {
                    speed.addTransientModifier(new AttributeModifier(STILL_ID, "Playing chess", -1.0D,
                            AttributeModifier.Operation.MULTIPLY_TOTAL));
                }
                hold(npc, seat);
                send(npc, true);
            } else if (seat.ticks % 5 == 1) {
                npc.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(seat.spot, 0.5F, 0));
                npc.getNavigation().moveTo(seat.spot.x, seat.spot.y, seat.spot.z, 0.6D);
            }
        }
    }

    private static boolean inDanger(ServerLevel level, AbstractVillager npc) {
        if (npc.getTarget() != null || npc.isOnFire() || npc.isPassenger()) return true;
        return npc.tickCount % 10 == 0 && !level.getEntitiesOfClass(Monster.class,
                npc.getBoundingBox().inflate(DANGER_RANGE, 4.0D, DANGER_RANGE),
                m -> m.isAlive() && npc.hasLineOfSight(m)).isEmpty();
    }

    private static void hold(AbstractVillager npc, Seat seat) {
        npc.getNavigation().stop();
        npc.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        npc.getBrain().eraseMemory(MemoryModuleType.PATH);
        if (npc.isSleeping()) npc.stopSleeping();
        npc.setZza(0.0F);
        npc.setXxa(0.0F);
        npc.setDeltaMovement(Vec3.ZERO);
        npc.setPos(seat.spot.x, seat.spot.y, seat.spot.z);
        double dx = seat.board.getX() + 0.5D - seat.spot.x, dz = seat.board.getZ() + 0.5D - seat.spot.z;
        if (dx * dx + dz * dz > 0.01D) {
            float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
            npc.setYRot(yaw);
            npc.yBodyRot = yaw;
            npc.yHeadRot = yaw;
        }
    }

    private static void standUp(AbstractVillager npc, Seat seat) {
        if (seat.phase == Phase.WALKING) {            // aún no se había sentado
            finish(npc, seat);
            SEATS.remove(npc.getUUID());
            return;
        }
        seat.phase = Phase.RISING;
        seat.ticks = 0;
        send(npc, false);
    }

    /** Peligro: se levanta de golpe, recupera su IA y el desafío termina. */
    private static void interrupt(AbstractVillager npc) {
        Seat seat = SEATS.remove(npc.getUUID());
        if (seat == null) return;
        finish(npc, seat);
        send(npc, false);
        if (npc.level() instanceof ServerLevel level && level.hasChunkAt(seat.board)
                && level.getBlockEntity(seat.board) instanceof ChessBoardBlockEntity board
                && npc.getUUID().equals(board.opponentId())) board.endChallenge();
    }

    /** Devuelve a la entidad su estado normal. */
    private static void finish(AbstractVillager npc, Seat seat) {
        AttributeInstance speed = npc.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(STILL_ID);
        npc.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        restoreHome(npc);
    }

    private static void restoreHome(AbstractVillager npc) {
        if (!npc.getPersistentData().contains(HOME_TAG)) return;
        CompoundTag home = npc.getPersistentData().getCompound(HOME_TAG);
        npc.getPersistentData().remove(HOME_TAG);
        npc.setPos(home.getDouble("X"), home.getDouble("Y"), home.getDouble("Z"));
    }

    private static void send(AbstractVillager npc, boolean seated) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> npc),
                new ChessSeatPacket(npc.getId(), seated, false));
    }

    // ---------------------------------------------------------------- interrupciones

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (event.getEntity() instanceof AbstractVillager npc && !npc.level().isClientSide) interrupt(npc);
    }

    /** El jugador se desconecta: el NPC se levanta. La partida sigue en el tablero (ver su regla de abandono). */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        MinecraftServer server = event.getEntity().getServer();
        if (server == null) return;
        for (Map.Entry<UUID, Seat> entry : new ArrayList<>(SEATS.entrySet())) {
            Seat seat = entry.getValue();
            if (!seat.player.equals(event.getEntity().getUUID())) continue;
            ServerLevel level = server.getLevel(seat.dimension);
            if (level != null && level.getEntity(entry.getKey()) instanceof AbstractVillager npc) standUp(npc, seat);
        }
    }

    /** Quien empieza a ver a un NPC ya sentado lo recibe sentado, sin animación. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        Seat seat = SEATS.get(event.getTarget().getUUID());
        if (seat != null && seat.phase == Phase.SEATED && event.getEntity() instanceof ServerPlayer player) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new ChessSeatPacket(event.getTarget().getId(), true, true));
        }
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof AbstractVillager npc)) return;
        Seat seat = SEATS.remove(npc.getUUID());
        if (seat != null) finish(npc, seat);
    }

    /** Un NPC sin IA guardado a media partida vuelve a su sitio al cargarse. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof AbstractVillager npc && !isSeated(npc)) {
            restoreHome(npc);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (Map.Entry<UUID, Seat> entry : SEATS.entrySet()) {
            ServerLevel level = event.getServer().getLevel(entry.getValue().dimension);
            if (level != null && level.getEntity(entry.getKey()) instanceof AbstractVillager npc) finish(npc, entry.getValue());
        }
        SEATS.clear();
    }
}
