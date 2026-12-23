package com.example.wolfwalkers.tavern;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.chess.ChessSeats;
import com.example.wolfwalkers.entity.WolfwalkerNpc;
import com.example.wolfwalkers.network.ChessSeatPacket;
import com.example.wolfwalkers.network.ModNetwork;
import com.example.wolfwalkers.village.VillagerHold;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * La vida de la taberna. Sus habitantes siguen sin IA vanilla (no se marchan ni buscan trabajo); esto les da lo que se
 * ve: se sientan en los taburetes, miran a quien entra, al tablero o al vecino, charlan, comen y beben, y quien está de
 * pie da paseos cortos alrededor de su sitio. Solo corre con un jugador cerca y no guarda nada salvo su sitio.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class TavernLife {
    private static final String HOME = "WwTavernHome";
    /** Marca el objeto que se les puso en la mano, para quitarlo aunque el juego se cierre a medio bocado. */
    private static final String HOLDING = "WwTavernItem";
    private static final double AWAKE_RANGE = 24.0D;
    private static final float TURN = 6.0F, NECK = 55.0F;
    private static final double STEP = 0.05D;

    private static final class Life {
        boolean awake, seated;
        float baseYaw;
        int think, gesture;
        boolean eating;
        @Nullable UUID watch;           // a quién mira (jugador o vecino)
        @Nullable Vec3 point;           // o qué punto
        @Nullable Vec3 walkTo;
    }

    private static final Map<UUID, Life> LIVES = new HashMap<>();

    private TavernLife() { }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof AbstractVillager npc) || !(npc.level() instanceof ServerLevel level)) return;
        if (!npc.isNoAi() || !npc.isAlive()) return;
        Life life = LIVES.get(npc.getUUID());
        if (life == null || npc.tickCount % 20 == 0) {
            if (npc.tickCount % 20 != 0 || !TavernResidents.isResident(npc)) return;
            if (life == null) LIVES.put(npc.getUUID(), life = start(npc));
            life.awake = level.getNearestPlayer(npc, AWAKE_RANGE) != null;
        }
        if (!life.awake) return;

        if (ChessSeats.isSeated(npc)) {             // juega contra un jugador: de eso se encarga ChessSeats
            stopGesture(npc, life);
            life.seated = false;                    // al volver hay que sentarlo otra vez
            life.walkTo = null;
            return;
        }
        boolean stool = onStool(level, npc);
        if (stool != life.seated) {
            life.seated = stool;
            if (stool) {
                life.baseYaw = stoolYaw(level, npc);
                ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> npc),
                        new ChessSeatPacket(npc.getId(), true, true));
            }
        }
        if (VillagerHold.isHeld(npc) || npc.isTrading()) {   // hablando con un jugador: atento y quieto
            stopGesture(npc, life);
            life.walkTo = null;
            Player talker = level.getNearestPlayer(npc, 8.0D);
            if (talker != null) face(npc, life, talker.getEyePosition());
            return;
        }

        if (--life.think <= 0) think(level, npc, life);
        if (life.gesture > 0) gesture(level, npc, life);
        if (life.walkTo != null) {
            walk(level, npc, life);
            return;
        }
        Vec3 target = life.point;
        if (life.watch != null && level.getEntity(life.watch) != null) target = level.getEntity(life.watch).getEyePosition();
        if (target != null) face(npc, life, target);
    }

    private static Life start(AbstractVillager npc) {
        Life life = new Life();
        life.baseYaw = npc.getYRot();
        life.think = 10 + npc.getRandom().nextInt(60);
        CompoundTag data = npc.getPersistentData();
        if (data.getBoolean(HOLDING)) {
            npc.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            data.remove(HOLDING);
        }
        return life;
    }

    // ---------------------------------------------------------------- decidir

    private static void think(ServerLevel level, AbstractVillager npc, Life life) {
        RandomSource random = npc.getRandom();
        life.think = 40 + random.nextInt(80);
        life.watch = null;
        life.point = null;

        Player guest = level.getNearestPlayer(npc, 6.0D);
        List<AbstractVillager> near = level.getEntitiesOfClass(AbstractVillager.class, npc.getBoundingBox().inflate(4.0D, 1.0D, 4.0D),
                other -> other != npc && other.isAlive() && TavernResidents.isResident(other) && npc.hasLineOfSight(other));
        AbstractVillager friend = near.isEmpty() ? null : near.get(random.nextInt(near.size()));
        BlockPos board = TavernResidents.boardOf(npc);
        int roll = random.nextInt(100);

        if (guest != null && npc.hasLineOfSight(guest) && roll < (board == null ? 40 : 15)) {
            life.watch = guest.getUUID();
        } else if (board != null) {
            if (roll < 85 || friend == null) life.point = Vec3.atCenterOf(board).add(0.0D, -0.4D, 0.0D);
            else life.watch = friend.getUUID();
            if (roll > 92) say(npc, SoundEvents.VILLAGER_AMBIENT);
        } else if (!life.seated && roll < 70 && (life.walkTo = stroll(level, npc)) != null) {
            life.think = 200;                              // un paseo
        } else if (friend != null && roll < 65) {          // una charla
            life.watch = friend.getUUID();
            Life other = LIVES.get(friend.getUUID());
            if (other != null && other.walkTo == null) {
                other.watch = npc.getUUID();
                other.think = life.think;
            }
            if (random.nextBoolean()) {
                say(npc, random.nextInt(4) == 0 ? SoundEvents.VILLAGER_CELEBRATE : SoundEvents.VILLAGER_TRADE);
                level.sendParticles(ParticleTypes.NOTE, npc.getX(), npc.getEyeY() + 0.5D, npc.getZ(), 1, 0.1D, 0.0D, 0.1D, 0.0D);
            }
        } else if (roll < 85 && life.gesture <= 0 && npc.getMainHandItem().isEmpty()) {
            startGesture(npc, life);
        } else {                                           // una mirada alrededor
            float yaw = (life.baseYaw + random.nextInt(91) - 45) * Mth.DEG_TO_RAD;
            life.point = npc.getEyePosition().add(-Mth.sin(yaw) * 3.0D, random.nextDouble() - 0.7D, Mth.cos(yaw) * 3.0D);
        }
    }

    // ---------------------------------------------------------------- comer y beber

    private static void startGesture(AbstractVillager npc, Life life) {
        boolean wolf = npc instanceof WolfwalkerNpc;
        if (wolf && ((WolfwalkerNpc) npc).isWolfForm()) return;
        Item[] drinks = {Items.HONEY_BOTTLE, Items.MILK_BUCKET};
        Item[] food = wolf ? new Item[]{Items.COOKED_RABBIT, Items.MUSHROOM_STEW, Items.SWEET_BERRIES}
                : new Item[]{Items.BREAD, Items.COOKED_PORKCHOP, Items.PUMPKIN_PIE};
        life.eating = npc.getRandom().nextInt(3) != 0;
        Item[] pool = life.eating ? food : drinks;
        npc.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(pool[npc.getRandom().nextInt(pool.length)]));
        npc.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        npc.getPersistentData().putBoolean(HOLDING, true);
        life.gesture = 100;
        life.think = 110;
    }

    private static void gesture(ServerLevel level, AbstractVillager npc, Life life) {
        if (--life.gesture <= 0) {
            stopGesture(npc, life);
            return;
        }
        if (life.gesture > 50 || life.gesture % 10 != 0) return;       // primero lo sostiene, después se lo toma
        level.playSound(null, npc.blockPosition(), life.eating ? SoundEvents.GENERIC_EAT : SoundEvents.GENERIC_DRINK,
                SoundSource.NEUTRAL, 0.25F, 0.9F + npc.getRandom().nextFloat() * 0.2F);
        if (life.eating && !npc.getMainHandItem().isEmpty()) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, npc.getMainHandItem().copy()),
                    npc.getX(), npc.getY() + (life.seated ? 0.8D : 1.3D), npc.getZ(), 4, 0.1D, 0.05D, 0.1D, 0.02D);
        }
    }

    private static void stopGesture(AbstractVillager npc, Life life) {
        life.gesture = 0;
        if (!npc.getPersistentData().getBoolean(HOLDING)) return;
        npc.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        npc.getPersistentData().remove(HOLDING);
    }

    private static void say(AbstractVillager npc, SoundEvent sound) {
        if (npc instanceof WolfwalkerNpc wolf && wolf.isWolfForm()) return;
        npc.playSound(sound, 0.5F, npc.getVoicePitch());
    }

    // ---------------------------------------------------------------- mirar y andar

    /** Gira poco a poco. Sentado solo mueve el cuello; de pie, el cuerpo acompaña. */
    private static void face(AbstractVillager npc, Life life, Vec3 target) {
        Vec3 d = target.subtract(npc.getEyePosition());
        double flat = Math.sqrt(d.x * d.x + d.z * d.z);
        if (flat < 0.05D) return;
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
        if (life.seated) yaw = life.baseYaw + Mth.clamp(Mth.wrapDegrees(yaw - life.baseYaw), -NECK, NECK);
        float pitch = Mth.clamp((float) (-Mth.atan2(d.y, flat) * Mth.RAD_TO_DEG), -30.0F, 40.0F);
        if (life.gesture > 0 && life.gesture <= 50) pitch += (life.gesture / 5) % 2 == 0 ? 12.0F : 0.0F;   // bocados
        npc.yHeadRot = Mth.approachDegrees(npc.yHeadRot, yaw, TURN);
        npc.setXRot(Mth.approachDegrees(npc.getXRot(), pitch, TURN));
        float body = life.seated ? life.baseYaw : Mth.approachDegrees(npc.getYRot(), npc.yHeadRot, TURN);
        npc.setYRot(body);
        npc.yBodyRot = body;
    }

    /** Un destino cercano a su sitio al que se llega en línea recta sin chocar, o null. */
    @Nullable
    private static Vec3 stroll(ServerLevel level, AbstractVillager npc) {
        CompoundTag data = npc.getPersistentData();
        if (!data.contains(HOME)) {
            CompoundTag home = new CompoundTag();
            home.putDouble("X", npc.getX());
            home.putDouble("Z", npc.getZ());
            data.put(HOME, home);
        }
        CompoundTag home = data.getCompound(HOME);
        RandomSource random = npc.getRandom();
        for (int attempt = 0; attempt < 8; attempt++) {
            Vec3 to = new Vec3(home.getDouble("X") + random.nextInt(5) - 2, npc.getY(), home.getDouble("Z") + random.nextInt(5) - 2);
            Vec3 line = to.subtract(npc.position());
            double length = line.length();
            if (length < 0.9D) continue;
            boolean clear = true;
            for (double s = 0.25D; clear && s <= length + 0.01D; s += 0.25D) {
                clear = free(level, npc, npc.position().add(line.scale(Math.min(s, length) / length)));
            }
            if (clear) return to;
        }
        return null;
    }

    private static boolean free(ServerLevel level, AbstractVillager npc, Vec3 at) {
        AABB box = npc.getBoundingBox().move(at.subtract(npc.position()));
        BlockPos below = BlockPos.containing(at.x, at.y - 0.1D, at.z);
        return level.noCollision(npc, box.deflate(0.01D))
                && !level.getBlockState(below).getCollisionShape(level, below).isEmpty();
    }

    private static void walk(ServerLevel level, AbstractVillager npc, Life life) {
        Vec3 line = life.walkTo.subtract(npc.position());
        double left = line.length();
        Vec3 next = left <= STEP ? life.walkTo : npc.position().add(line.scale(STEP / left));
        // si alguien se cruza, se para
        if (left <= STEP || !free(level, npc, next) || level.getNearestPlayer(next.x, next.y, next.z, 1.0D, false) != null) {
            life.walkTo = null;
            life.think = 20;
            life.baseYaw = npc.getYRot();
            return;
        }
        float yaw = (float) (Mth.atan2(line.z, line.x) * Mth.RAD_TO_DEG) - 90.0F;
        float body = Mth.approachDegrees(npc.getYRot(), yaw, 15.0F);
        npc.setYRot(body);
        npc.yBodyRot = body;
        npc.yHeadRot = body;
        npc.setXRot(0.0F);
        npc.setPos(next.x, next.y, next.z);
    }

    // ---------------------------------------------------------------- los taburetes

    private static boolean onStool(ServerLevel level, AbstractVillager npc) {
        if (Math.abs(npc.getY() - Math.floor(npc.getY()) - 0.5D) > 0.05D) return false;
        BlockState state = level.getBlockState(npc.blockPosition());
        return (state.getBlock() instanceof StairBlock && state.getValue(StairBlock.HALF) == Half.BOTTOM)
                || (state.getBlock() instanceof SlabBlock && state.getValue(SlabBlock.TYPE) == SlabType.BOTTOM);
    }

    /** El respaldo de la escalera queda detrás: se sienta mirando al lado contrario de su FACING. */
    private static float stoolYaw(ServerLevel level, AbstractVillager npc) {
        BlockState state = level.getBlockState(npc.blockPosition());
        return state.getBlock() instanceof StairBlock ? state.getValue(StairBlock.FACING).getOpposite().toYRot() : npc.getYRot();
    }

    /** Quien empieza a verlo lo recibe ya sentado. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        Life life = LIVES.get(event.getTarget().getUUID());
        if (life != null && life.seated && event.getEntity() instanceof ServerPlayer player) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new ChessSeatPacket(event.getTarget().getId(), true, true));
        }
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide()) LIVES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        LIVES.clear();
    }
}
