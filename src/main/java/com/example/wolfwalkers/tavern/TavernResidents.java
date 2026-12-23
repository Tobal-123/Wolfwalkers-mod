package com.example.wolfwalkers.tavern;

import com.example.wolfwalkers.chess.ChessBoardBlockEntity;
import com.example.wolfwalkers.chess.ChessSeats;
import com.example.wolfwalkers.entity.WolfwalkerNpc;
import com.example.wolfwalkers.trader.TavernFinder;
import com.example.wolfwalkers.trader.Traveler;
import com.example.wolfwalkers.util.Lang;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.npc.AbstractVillager;
import org.jetbrains.annotations.Nullable;

/**
 * Los habitantes de las tabernas están quietos (NoAI), pero no son decorado: se puede hablar y comerciar con ellos.
 * Las tabernas nuevas los marcan en la plantilla; los de tabernas ya generadas se reconocen por estar quietos, ser
 * persistentes y estar dentro de la estructura, y quedan marcados desde entonces.
 */
public final class TavernResidents {
    private static final String TAG = "WwTavern";
    private static final double BOARD_REACH = 1.75D;
    private static final int BUSY_LINES = 3;

    private TavernResidents() { }

    public static boolean isResident(AbstractVillager villager) {
        if (villager instanceof Traveler) return false;
        CompoundTag data = villager.getPersistentData();
        if (data.getBoolean(TAG)) return true;
        if (!(villager.level() instanceof ServerLevel level) || !villager.isNoAi() || !villager.isPersistenceRequired()
                || !TavernFinder.contains(level, villager.blockPosition())) return false;
        data.putBoolean(TAG, true);
        return true;
    }

    /** ¿Está en mitad de una partida? Vale para un desafío contra un jugador y para las partidas entre clientes. */
    public static boolean isPlaying(AbstractVillager villager) {
        return ChessSeats.isBusy(villager) || boardOf(villager) != null;
    }

    /** El tablero donde este habitante juega ahora mismo con otro cliente, o null. */
    @Nullable
    public static BlockPos boardOf(AbstractVillager villager) {
        if (!(villager.level() instanceof ServerLevel level) || !isResident(villager)) return null;
        BlockPos at = villager.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(2, 2, 2))) {
            if (level.getBlockEntity(p) instanceof ChessBoardBlockEntity board
                    && board.mode() == ChessBoardBlockEntity.MODE_SPECTATE && !board.game().isOver()) {
                double dx = p.getX() + 0.5D - villager.getX(), dz = p.getZ() + 0.5D - villager.getZ();
                if (dx * dx + dz * dz <= BOARD_REACH * BOARD_REACH) return p.immutable();
            }
        }
        return null;
    }

    /** La respuesta de quien está jugando: no abre menús ni lo mueve del sitio. */
    public static void sayBusy(ServerPlayer player, AbstractVillager villager) {
        player.sendSystemMessage(Component.literal("<").append(villager.getDisplayName()).append("> ")
                .append(Lang.tr("talk.wolfwalkers.tavern.playing." + villager.getRandom().nextInt(BUSY_LINES))));
        villager.playSound(villager instanceof WolfwalkerNpc npc && npc.isWolfForm()
                ? SoundEvents.WOLF_GROWL : SoundEvents.VILLAGER_NO, 1.0F, 1.0F);
    }
}
