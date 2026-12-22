package com.example.wolfwalkers.chess;

import com.example.wolfwalkers.network.ChessStatePacket;
import com.example.wolfwalkers.network.ModNetwork;
import com.example.wolfwalkers.registry.ModBlockEntities;
import com.example.wolfwalkers.registry.ModSounds;
import com.example.wolfwalkers.util.Lang;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.PacketDistributor;

import org.jetbrains.annotations.Nullable;

import java.util.Random;
import java.util.UUID;

/**
 * La partida vive en el bloque, no en la pantalla: cerrar la interfaz (Esc) no pierde nada, y al recoger el tablero
 * la partida viaja en el ítem ({@code BlockEntityTag}) y sigue al volver a colocarlo.
 *
 * Modos: 0 = jugador contra jugador, 1 = jugador contra la IA, 2 = la IA juega contra sí misma (para las tabernas).
 * Un desafío a un aldeano ({@link ChessChallenge}) pone el tablero en modo 1 "bloqueado": el nivel de la IA es el de
 * ese aldeano y no se puede cambiar; al terminar o al alejarse el jugador, el tablero vuelve a lo que era.
 */
public class ChessBoardBlockEntity extends BlockEntity {
    public static final int MODE_PVP = 0, MODE_AI = 1, MODE_SPECTATE = 2;
    /** Un asiento se libera si su dueño se aleja de más de esto (o se desconecta). */
    private static final double SEAT_RANGE = 24.0D;
    private static final int AI_DELAY = 24;          // ticks de "pensar" antes de que la IA mueva (deja ver la animación)
    private static final int SPECTATE_DELAY = 80;
    private static final int RESTART_DELAY = 300;
    /** Descanso entre dos partidas de clientes (2 min): así se puede hablar con ellos. */
    private static final int SPECTATE_BREAK = 2400;
    private static final int LONELY_LIMIT = 1200;    // 1 minuto sin nadie cerca: el desafío se da por terminado

    private ChessGame game = new ChessGame();
    private int mode = MODE_PVP;
    private int aiLevel = ChessAI.Level.CASUAL.ordinal();
    /** En modo IA: el humano juega con blancas (true) o con negras (false). */
    private boolean humanWhite = true;
    /** Qué cultura lleva las blancas: Wolfwalkers (true, lo habitual) o aldeanos (false). Solo cambia el aspecto. */
    private boolean wolfWhite = true;
    private UUID seatWhite, seatBlack;
    private int wait;

    // desafío a un aldeano
    private boolean locked;
    private String opponentName = "";
    private UUID opponentId, challenger;
    private int modeBefore = MODE_PVP;
    private boolean resultHandled;
    private int lonely;

    public ChessBoardBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHESS_BOARD.get(), pos, state);
    }

    public ChessGame game() { return game; }
    public int mode() { return mode; }
    public int aiLevel() { return aiLevel; }
    public boolean humanWhite() { return humanWhite; }
    public boolean wolfWhite() { return wolfWhite; }
    public boolean locked() { return locked; }
    public String opponentName() { return opponentName; }
    @Nullable public UUID opponentId() { return opponentId; }
    @Nullable public UUID challenger() { return challenger; }
    /** ¿Sigue en marcha un desafío contra este NPC? */
    public boolean isPlayingAgainst(UUID npc) { return locked && !game.isOver() && npc.equals(opponentId); }

    // ------------------------------------------------------------ acciones (siempre en el servidor)

    /** ¿Puede este jugador mover las piezas del bando que juega ahora? */
    private boolean mayMove(ServerPlayer player) {
        if (game.isOver()) return false;
        boolean white = game.whiteToMove();
        if (mode == MODE_SPECTATE) return false;
        if (mode == MODE_AI) return white == humanWhite && (!locked || challenger == null || challenger.equals(player.getUUID()));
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
        announceCheck();
        changed();
        return true;
    }

    public void reset() {
        game.reset();
        seatWhite = seatBlack = null;
        wait = AI_DELAY;
        resultHandled = false;
        changed();
        if (locked && level instanceof ServerLevel sl) ChessSeats.sit(sl, this);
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
        if (locked) return;
        newMode = Math.floorMod(newMode, 3);
        if (newMode == mode) return;
        mode = newMode;
        seatWhite = seatBlack = null;
        wait = AI_DELAY;
        changed();
    }

    public void setLevel(int level) {
        if (locked) return;                               // el nivel de un rival no se elige
        aiLevel = Math.floorMod(level, ChessAI.Level.values().length);
        changed();
    }

    /** Cambia de bando contra la IA (reinicia la partida). Contra un rival, las culturas se quedan con sus bandos. */
    public void swapSides() {
        humanWhite = !humanWhite;
        if (locked) wolfWhite = !wolfWhite;
        reset();
    }

    public void swapCultures() {
        wolfWhite = !wolfWhite;
        changed();
    }

    // -------------------------------------------------------------- desafío

    /** Empieza una partida contra un aldeano: su nivel, su nombre y su cultura (la del jugador es la contraria). */
    public void startChallenge(ServerPlayer player, AbstractVillager opponent, ChessAI.Level level, boolean opponentIsWolf) {
        if (!locked) modeBefore = mode;
        mode = MODE_AI;
        aiLevel = level.ordinal();
        locked = true;
        opponentName = opponent.getDisplayName().getString();
        opponentId = opponent.getUUID();
        challenger = player.getUUID();
        humanWhite = true;
        wolfWhite = !opponentIsWolf;
        lonely = 0;
        reset();
    }

    public void endChallenge() {
        if (!locked) return;
        locked = false;
        opponentName = "";
        opponentId = null;
        challenger = null;
        mode = modeBefore;
        seatWhite = seatBlack = null;
        wait = AI_DELAY;
        changed();
    }

    /** ¿Hay una partida de un desafío en marcha que otro jugador no debería pisar? */
    public boolean busyFor(ServerPlayer player) {
        if (!locked || challenger == null || challenger.equals(player.getUUID()) || game.isOver() || game.history().isEmpty()) return false;
        return seatHeld(challenger);
    }

    private void finishChallenge(ServerLevel sl) {
        resultHandled = true;
        ServerPlayer player = challenger == null ? null : sl.getServer().getPlayerList().getPlayer(challenger);
        Entity opponent = opponentId == null ? null : sl.getEntity(opponentId);
        ChessGame.Status status = game.status();
        boolean decided = status == ChessGame.Status.CHECKMATE || status == ChessGame.Status.RESIGNED;
        boolean humanWon = decided && game.whiteWon() == humanWhite;
        if (player != null) {
            if (humanWon) player.displayClientMessage(Lang.tr("message.wolfwalkers.chess.win", opponentName), false);
            else if (decided) player.displayClientMessage(Lang.tr("message.wolfwalkers.chess.lose", opponentName), false);
            else player.displayClientMessage(Lang.tr("message.wolfwalkers.chess.drawn", opponentName), false);
        }
        if (opponent instanceof AbstractVillager villager && villager.isAlive()) {
            villager.playSound(humanWon ? SoundEvents.VILLAGER_NO : SoundEvents.VILLAGER_YES, 1.0F, villager.isBaby() ? 1.5F : 1.0F);
            if (humanWon && player != null) payPrize(sl, player, villager);
        }
    }

    /** Quien pierde paga, pero un aldeano solo paga una vez al día: no se puede exprimir a uno con partidas seguidas. */
    private void payPrize(ServerLevel sl, ServerPlayer player, AbstractVillager villager) {
        CompoundTag data = villager.getPersistentData();
        long now = sl.getGameTime();
        if (data.contains("WwChessPaid") && now - data.getLong("WwChessPaid") < 24_000L) {
            player.displayClientMessage(Lang.tr("message.wolfwalkers.chess.nopay", opponentName), false);
            return;
        }
        data.putLong("WwChessPaid", now);
        ItemStack prize = villager.isBaby() ? new ItemStack(Items.COOKIE, 2)
                : new ItemStack(Items.EMERALD, new int[]{1, 2, 4}[Math.min(2, aiLevel)]);
        player.displayClientMessage(Lang.tr("message.wolfwalkers.chess.paid", opponentName, prize.getCount(), prize.getHoverName()), false);
        if (!player.getInventory().add(prize)) player.drop(prize, false);
    }

    // --------------------------------------------------------------- sonidos

    /**
     * Se llama justo después de cada jugada (nunca al cargar o reenviar el estado, así que suena una sola vez).
     * Suena la voz del bando que da el jaque: aullido si son los Wolfwalkers, cuerno si son los aldeanos.
     */
    private void announceCheck() {
        if (level == null || level.isClientSide || !game.position().isInCheck(game.whiteToMove())) return;
        boolean moverWasWhite = !game.whiteToMove();
        boolean wolves = moverWasWhite == wolfWhite;
        level.playSound(null, worldPosition, (wolves ? ModSounds.CHESS_CHECK_WOLF : ModSounds.CHESS_CHECK_VILLAGER).get(),
                SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    // ------------------------------------------------------------------- IA

    public static void serverTick(Level level, BlockPos pos, BlockState state, ChessBoardBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        if (be.locked && level.getGameTime() % 20 == 0) {
            boolean near = sl.getNearestPlayer(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 12.0D, false) != null;
            be.lonely = near ? 0 : be.lonely + 20;
            if (be.lonely >= LONELY_LIMIT) {          // el jugador se fue: el tablero vuelve a ser lo que era
                be.endChallenge();
                return;
            }
        }
        if (be.mode == MODE_PVP) return;
        if (level.getGameTime() % 4 != 0) return;
        // nada de gastar CPU si nadie está mirando
        if (sl.getNearestPlayer(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 32.0D, false) == null) return;
        be.wait -= 4;
        if (be.wait > 0) return;
        if (be.game.isOver()) {
            if (be.mode == MODE_SPECTATE) {
                be.aiLevel = new Random(level.getGameTime() ^ pos.asLong()).nextInt(ChessAI.Level.values().length);   // cada partida, otro nivel
                be.reset();                                // una partida nueva tras un rato, para que la taberna siga viva
            } else {
                be.wait = 1 << 20;                         // contra la IA: la partida terminada espera al jugador
            }
            return;
        }
        boolean aiTurn = be.mode == MODE_SPECTATE || be.game.whiteToMove() != be.humanWhite;
        if (!aiTurn) return;
        ChessAI.Level lv = ChessAI.Level.values()[be.aiLevel];
        ChessMove move = new ChessAI(lv, new Random(level.getGameTime() ^ pos.asLong())).chooseMove(be.game.position());
        if (move != null && be.game.play(move)) be.announceCheck();
        boolean watch = be.mode == MODE_SPECTATE;
        be.wait = be.game.isOver() ? (watch ? SPECTATE_BREAK : RESTART_DELAY) : watch ? SPECTATE_DELAY : AI_DELAY;
        be.changed();
    }

    // ----------------------------------------------------------------- red

    /** Lo que ve cualquiera que pase junto al tablero (las figuras en 3D sobre el bloque): la partida entera. */
    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void changed() {
        setChanged();
        if (level instanceof ServerLevel sl) {
            sl.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            if (locked && game.isOver() && !resultHandled) finishChallenge(sl);
            ChessStatePacket packet = ChessStatePacket.of(this, false);
            ModNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D, 24.0D,
                    sl.dimension())), packet);
        }
    }

    public void open(ServerPlayer player) {
        // una partida que quedó a medias (desconexión, reinicio del servidor) vuelve a sentar a su rival
        if (locked && !game.isOver() && player.getUUID().equals(challenger) && level instanceof ServerLevel sl) {
            ChessSeats.sit(sl, this);
        }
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
        tag.putBoolean("WolfWhite", wolfWhite);
        tag.putInt("Result", game.status().ordinal());
        tag.putBoolean("WhiteWon", game.whiteWon());
        tag.putBoolean("Locked", locked);
        tag.putInt("ModeBefore", modeBefore);
        tag.putString("Opponent", opponentName);
        if (opponentId != null) tag.putUUID("OpponentId", opponentId);
        if (challenger != null) tag.putUUID("Challenger", challenger);
        tag.putBoolean("ResultHandled", resultHandled);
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
        wolfWhite = !tag.contains("WolfWhite") || tag.getBoolean("WolfWhite");
        locked = tag.getBoolean("Locked");
        modeBefore = Math.floorMod(tag.getInt("ModeBefore"), 3);
        opponentName = tag.getString("Opponent");
        opponentId = tag.hasUUID("OpponentId") ? tag.getUUID("OpponentId") : null;
        challenger = tag.hasUUID("Challenger") ? tag.getUUID("Challenger") : null;
        resultHandled = tag.getBoolean("ResultHandled");
        wait = mode == MODE_SPECTATE && game.isOver() ? SPECTATE_BREAK : AI_DELAY;
    }
}
