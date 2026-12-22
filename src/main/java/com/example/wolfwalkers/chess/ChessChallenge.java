package com.example.wolfwalkers.chess;

import com.example.wolfwalkers.entity.WolfwalkerNpc;
import com.example.wolfwalkers.entity.WolfwalkerRole;
import com.example.wolfwalkers.trader.Traveler;
import com.example.wolfwalkers.util.Lang;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.AbstractVillager;
import org.jetbrains.annotations.Nullable;

/**
 * Jugar al ajedrez con un aldeano. Cada uno juega a su nivel, que sale de su identidad (siempre el mismo, así que
 * "el viejo del fondo" gana siempre y "el del sombrero" se deja ganar). Los niños son flojos en general, pero uno de cada
 * cinco ya ha aprendido algo. El viajero que vende el tablero y los sabios de los Wolfwalkers (el chamán y el ermitaño)
 * juegan mejor que la media.
 */
public final class ChessChallenge {
    /** Un tablero tiene que estar a esta distancia del aldeano (una mesa de la taberna). */
    private static final int RANGE_XZ = 6, RANGE_Y = 3;

    private ChessChallenge() { }

    /** El nivel de un aldeano (0 novato, 1 casual, 2 hábil), estable para toda su vida. */
    public static ChessAI.Level levelFor(AbstractVillager villager) {
        long bits = villager.getUUID().getMostSignificantBits() * 31L + villager.getUUID().getLeastSignificantBits();
        int roll = Math.floorMod((int) ((bits >>> 7) ^ (bits >>> 33)), 100);
        if (villager.isBaby()) return roll < 80 ? ChessAI.Level.NOVICE : ChessAI.Level.CASUAL;
        int boost = 0;
        if (villager instanceof Traveler) boost += 25;
        if (villager instanceof WolfwalkerNpc npc && (npc.getRole() == WolfwalkerRole.SHAMAN || npc.getRole() == WolfwalkerRole.HERMIT)) boost += 20;
        roll = Math.min(99, roll + boost);
        return roll < 30 ? ChessAI.Level.NOVICE : roll < 75 ? ChessAI.Level.CASUAL : ChessAI.Level.SKILLED;
    }

    @Nullable
    public static ChessBoardBlockEntity boardNear(ServerLevel level, BlockPos center) {
        ChessBoardBlockEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-RANGE_XZ, -RANGE_Y, -RANGE_XZ), center.offset(RANGE_XZ, RANGE_Y, RANGE_XZ))) {
            if (level.getBlockEntity(p) instanceof ChessBoardBlockEntity be) {
                // mejor un tablero libre que el de la partida de los clientes de la taberna
                double distance = p.distSqr(center) + (be.mode() == ChessBoardBlockEntity.MODE_SPECTATE ? 400.0D : 0.0D);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = be;
                }
            }
        }
        return best;
    }

    public static void start(ServerPlayer player, AbstractVillager villager) {
        ServerLevel level = player.serverLevel();
        ChessBoardBlockEntity board = boardNear(level, villager.blockPosition());
        if (board == null) {
            player.displayClientMessage(Lang.tr("message.wolfwalkers.chess.noboard", villager.getDisplayName()), true);
            return;
        }
        if (board.busyFor(player) || ChessSeats.playingWithOther(villager, player)) {
            player.displayClientMessage(Lang.tr("message.wolfwalkers.chess.busy"), true);
            return;
        }
        board.startChallenge(player, villager, levelFor(villager), villager instanceof WolfwalkerNpc);
        board.open(player);
    }
}
