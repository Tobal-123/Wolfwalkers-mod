package com.example.wolfwalkers.chess;

import com.example.wolfwalkers.registry.ModBlockEntities;
import com.example.wolfwalkers.network.ChessStatePacket;
import com.example.wolfwalkers.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.PacketDistributor;

import java.util.Random;
import java.util.UUID;

/**
 * La partida vive en el bloque, no en la pantalla: cerrar la interfaz (Esc) no pierde nada, y al recoger el tablero
 * la partida viaja en el ítem ({@code BlockEntityTag}) y sigue al volver a colocarlo.
 *
 * Modos: 0 = jugador contra jugador, 1 = jugador contra la IA, 2 = la IA juega contra sí misma (para las tabernas).
 */
public class ChessBoardBlockEntity extends BlockEntity {
    public static final int MODE_PVP = 0, MODE_AI = 1, MODE_SPECTATE = 2;
    /** Un asiento se libera si su dueño se aleja de más de esto (o se desconecta). */
    private static final double SEAT_RANGE = 24.0D;
    private static final int AI_DELAY = 24;          // ticks de "pensar" antes de que la IA mueva (deja ver la animación)
    private static final int SPECTATE_DELAY = 80;
    private static final int RESTART_DELAY = 300;

    private ChessGame game = new ChessGame();
    private int mode = MODE_PVP;
    private int aiLevel = ChessAI.Level.CASUAL.ordinal();
    /** En modo IA: el humano juega con blancas (true) o con negras (false). */
    private boolean humanWhite = true;
    private UUID seatWhite, seatBlack;
    private int wait;

    public ChessBoardBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHESS_BOARD.get(), pos, state);
    }

    public ChessGame game() { return game; }
    public int mode() { return mode; }
    public int aiLevel() { return aiLevel; }
    public boolean humanWhite() { return humanWhite; }

    // ------------------------------------------------------------ acciones (siempre en el servidor)

    /** ¿Puede este jugador mover las piezas del bando que juega ahora? */
    private boolean mayMove(ServerPlayer player) {
        if (game.isOver()) return false;
        boolean white = game.whiteToMove();
        if (mode == MODE_SPECTATE) return false;
        if (mode == MODE_AI) return white == humanWhite;
        UUID seat = white ? seatWhite : seatBlack;
        if (seat != null && !seat.equals(player.getUUID()) && seatHeld(seat)) return false;
        return true;
    }

    private boolean seatHeld(UUID id) {
        if (!(level instanceof ServerLevel sl)) return false;
        Player p = sl.getPlayerByUUID(id);
        return p != null && p.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY(), worldPosition.getZ() + 0.5D)
                <= SEAT_RANGE * SEAT_RANGE;
    }

    public boolean tryMove(ServerPlayer player, int from, int to, int promo) {
        if (!mayMove(player) || !game.play(from, to, promo)) return false;
        // el bando que acaba de mover queda reservado para quien movió
        if (mode == MODE_PVP) {
            if (!game.whiteToMove()) seatWhite = player.getUUID(); else seatBlack = player.getUUID();
        }
        wait = AI_DELAY;
        changed();
        return true;
    }

    public void reset() {
        game.reset();
        seatWhite = seatBlack = null;
        wait = AI_DELAY;
        changed();
    }

    public void resign(ServerPlayer player) {
        if (game.isOver()) return;
        boolean white = mode == MODE_AI ? humanWhite : game.whiteToMove();
        game.resign(white);
        changed();
    }

    public void offerDraw() {
        // contra la IA o en solitario se acepta de inmediato; entre jugadores basta con que ya haya movido alguien
        if (!game.isOver() && !game.history().isEmpty()) {
            game.agreeDraw();
            changed();
        }
    }

    public void releaseSeats(ServerPlayer player) {
        if (player.getUUID().equals(seatWhite)) seatWhite = null;
        if (player.getUUID().equals(seatBlack)) seatBlack = null;
        changed();
    }

    public void setMode(int newMode) {
        newMode = Math.floorMod(newMode, 3);
        if (newMode == mode) return;
        mode = newMode;
        seatWhite = seatBlack = null;
        wait = AI_DELAY;
        changed();
    }

    public void setLevel(int level) {
        aiLevel = Math.floorMod(level, ChessAI.Level.values().length);
        changed();
    }

    /** Cambia de bando contra la IA (reinicia la partida). */
    public void swapSides() {
        humanWhite = !humanWhite;
        reset();
    }

    // ------------------------------------------------------------------- IA

    public static void serverTick(Level level, BlockPos pos, BlockState state, ChessBoardBlockEntity be) {
        if (be.mode == MODE_PVP || !(level instanceof ServerLevel sl)) return;
        if (level.getGameTime() % 4 != 0) return;
        // nada de gastar CPU si nadie está mirando
        if (sl.getNearestPlayer(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 32.0D, false) == null) return;
        be.wait -= 4;
        if (be.wait > 0) return;
        if (be.game.isOver()) {
            if (be.mode == MODE_SPECTATE) be.reset();         // una partida nueva tras un rato, para que la taberna siga viva
            else be.wait = 1 << 20;                           // contra la IA: la partida terminada espera al jugador
            return;
        }
        boolean aiTurn = be.mode == MODE_SPECTATE || be.game.whiteToMove() != be.humanWhite;
        if (!aiTurn) return;
        ChessAI.Level lv = ChessAI.Level.values()[be.aiLevel];
        ChessMove move = new ChessAI(lv, new Random(level.getGameTime() ^ pos.asLong())).chooseMove(be.game.position());
        if (move != null) be.game.play(move);
        be.wait = be.game.isOver() ? RESTART_DELAY : be.mode == MODE_SPECTATE ? SPECTATE_DELAY : AI_DELAY;
        be.changed();
    }

    // ----------------------------------------------------------------- red

    private void changed() {
        setChanged();
        if (level instanceof ServerLevel sl) {
            ChessStatePacket packet = ChessStatePacket.of(this, false);
            ModNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D, 24.0D,
                    sl.dimension())), packet);
        }
    }

    public void open(ServerPlayer player) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), ChessStatePacket.of(this, true));
    }

    // ------------------------------------------------------------------ NBT

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("StartFen", game.startFen());
        tag.putIntArray("Moves", game.encodedHistory());
        tag.putInt("Mode", mode);
        tag.putInt("AiLevel", aiLevel);
        tag.putBoolean("HumanWhite", humanWhite);
        tag.putInt("Result", game.status().ordinal());
        tag.putBoolean("WhiteWon", game.whiteWon());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        String fen = tag.contains("StartFen") ? tag.getString("StartFen") : Position.START_FEN;
        try {
            game = ChessGame.restore(fen, tag.getIntArray("Moves"), tag.getInt("Result"), tag.getBoolean("WhiteWon"));
        } catch (IllegalArgumentException e) {
            game = new ChessGame();                       // guardado ilegible: partida nueva, nunca un fallo al cargar
        }
        mode = Math.floorMod(tag.getInt("Mode"), 3);
        aiLevel = Math.floorMod(tag.getInt("AiLevel"), ChessAI.Level.values().length);
        humanWhite = !tag.contains("HumanWhite") || tag.getBoolean("HumanWhite");
        wait = AI_DELAY;
    }
}
