package com.example.wolfwalkers.network;

import com.example.wolfwalkers.chess.ChessBoardBlockEntity;
import com.example.wolfwalkers.chess.ChessGame;
import com.example.wolfwalkers.client.ChessScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Servidor -> cliente: el estado completo de una partida (FEN inicial + jugadas), de modo que la pantalla reconstruye
 * el mismo {@link ChessGame} que el servidor y puede calcular por sí misma los movimientos legales que resalta.
 * {@code open} = abrir la pantalla (clic en el tablero); si no, solo actualiza una pantalla ya abierta de ese tablero.
 */
public class ChessStatePacket {
    public final BlockPos pos;
    public final boolean open;
    public final String startFen;
    public final int[] moves;
    public final int mode, aiLevel;
    public final boolean humanWhite;
    public final int result;
    public final boolean whiteWon;
    public final boolean wolfWhite, locked;
    public final String opponent;

    public ChessStatePacket(BlockPos pos, boolean open, String startFen, int[] moves, int mode, int aiLevel,
                            boolean humanWhite, int result, boolean whiteWon,
                            boolean wolfWhite, boolean locked, String opponent) {
        this.pos = pos;
        this.open = open;
        this.startFen = startFen;
        this.moves = moves;
        this.mode = mode;
        this.aiLevel = aiLevel;
        this.humanWhite = humanWhite;
        this.result = result;
        this.whiteWon = whiteWon;
        this.wolfWhite = wolfWhite;
        this.locked = locked;
        this.opponent = opponent;
    }

    public static ChessStatePacket of(ChessBoardBlockEntity be, boolean open) {
        ChessGame g = be.game();
        return new ChessStatePacket(be.getBlockPos(), open, g.startFen(), g.encodedHistory(), be.mode(), be.aiLevel(),
                be.humanWhite(), g.status().ordinal(), g.whiteWon(), be.wolfWhite(), be.locked(), be.opponentName());
    }

    public static void encode(ChessStatePacket m, FriendlyByteBuf buf) {
        buf.writeBlockPos(m.pos);
        buf.writeBoolean(m.open);
        buf.writeUtf(m.startFen);
        buf.writeVarIntArray(m.moves);
        buf.writeByte(m.mode);
        buf.writeByte(m.aiLevel);
        buf.writeBoolean(m.humanWhite);
        buf.writeByte(m.result);
        buf.writeBoolean(m.whiteWon);
        buf.writeBoolean(m.wolfWhite);
        buf.writeBoolean(m.locked);
        buf.writeUtf(m.opponent);
    }

    public static ChessStatePacket decode(FriendlyByteBuf buf) {
        return new ChessStatePacket(buf.readBlockPos(), buf.readBoolean(), buf.readUtf(), buf.readVarIntArray(),
                buf.readByte(), buf.readByte(), buf.readBoolean(), buf.readByte(), buf.readBoolean(),
                buf.readBoolean(), buf.readBoolean(), buf.readUtf());
    }

    public static void handle(ChessStatePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ChessScreen.receive(msg)));
        ctx.get().setPacketHandled(true);
    }
}
