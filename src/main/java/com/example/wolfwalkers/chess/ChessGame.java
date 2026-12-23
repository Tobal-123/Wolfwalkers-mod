package com.example.wolfwalkers.chess;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Una partida: posición actual, historial de jugadas (para deshacer/guardar/reiniciar) y resultado.
 * Es la única clase que debería tocar el resto del mod; sirve igual para jugador contra jugador,
 * contra la IA y para los NPC de las tabernas.
 */
public final class ChessGame {

    public enum Status {
        PLAYING, CHECKMATE, STALEMATE, DRAW_FIFTY, DRAW_REPETITION, DRAW_MATERIAL, RESIGNED, DRAW_AGREED;

        public boolean isOver() {
            return this != PLAYING;
        }
    }

    private Position pos;
    private final String startFen;
    private final List<ChessMove> history = new ArrayList<>();
    private final Map<String, Integer> seen = new HashMap<>();
    private Status status = Status.PLAYING;
    /** Si terminó por rendición: quién ganó. */
    private boolean whiteWon;

    public ChessGame() {
        this(Position.START_FEN);
    }

    public ChessGame(String fen) {
        this.startFen = fen;
        this.pos = Position.fromFen(fen);
        seen.merge(pos.repetitionKey(), 1, Integer::sum);
        refreshStatus();
    }

    /** Reconstruye una partida guardada: FEN inicial + lista de jugadas codificadas. */
    public static ChessGame restore(String startFen, int[] encodedMoves) {
        ChessGame g = new ChessGame(startFen);
        for (int e : encodedMoves) {
            if (!g.play(ChessMove.decode(e))) break; // guardado corrupto: nos quedamos con lo válido
        }
        return g;
    }

    /** Como {@link #restore(String, int[])} y además recupera rendición o tablas pactadas, que no se deducen de las jugadas. */
    public static ChessGame restore(String startFen, int[] encodedMoves, int resultOrdinal, boolean whiteWon) {
        ChessGame g = restore(startFen, encodedMoves);
        Status[] all = Status.values();
        if (!g.isOver() && resultOrdinal >= 0 && resultOrdinal < all.length) {
            if (all[resultOrdinal] == Status.RESIGNED) g.resign(!whiteWon);
            else if (all[resultOrdinal] == Status.DRAW_AGREED) g.agreeDraw();
        }
        return g;
    }

    public Position position() { return pos; }
    public Status status() { return status; }
    public boolean isOver() { return status.isOver(); }
    public boolean whiteToMove() { return pos.whiteToMove; }
    public String startFen() { return startFen; }
    public List<ChessMove> history() { return List.copyOf(history); }
    public boolean inCheck() { return !isOver() && pos.isInCheck(pos.whiteToMove); }

    /** Ganador (true = blancas) cuando hay jaque mate o rendición; sin sentido en tablas. */
    public boolean whiteWon() {
        return status == Status.CHECKMATE ? !pos.whiteToMove : whiteWon;
    }

    public boolean isDraw() {
        return switch (status) {
            case STALEMATE, DRAW_FIFTY, DRAW_REPETITION, DRAW_MATERIAL, DRAW_AGREED -> true;
            default -> false;
        };
    }

    public List<ChessMove> legalMoves() {
        return isOver() ? List.of() : pos.legalMoves();
    }

    public List<ChessMove> legalMovesFrom(int sq) {
        return isOver() ? List.of() : pos.legalMovesFrom(sq);
    }

    /** Juega un movimiento. Devuelve {@code false} (sin cambiar nada) si es ilegal o la partida terminó. */
    public boolean play(ChessMove m) {
        if (isOver() || !pos.isLegal(m)) return false;
        pos = pos.applyUnchecked(m);
        history.add(m);
        seen.merge(pos.repetitionKey(), 1, Integer::sum);
        refreshStatus();
        return true;
    }

    /** Variante cómoda para la interfaz: completa la promoción a dama si no se indicó. */
    public boolean play(int from, int to, int promo) {
        ChessMove m = pos.findLegal(from, to, promo);
        return m != null && play(m);
    }

    public void resign(boolean whiteResigns) {
        if (isOver()) return;
        status = Status.RESIGNED;
        whiteWon = !whiteResigns;
    }

    public void agreeDraw() {
        if (!isOver()) status = Status.DRAW_AGREED;
    }

    /** Vuelve a la posición inicial (reiniciar partida). */
    public void reset() {
        pos = Position.fromFen(startFen);
        history.clear();
        seen.clear();
        seen.merge(pos.repetitionKey(), 1, Integer::sum);
        status = Status.PLAYING;
        refreshStatus();
    }

    public int[] encodedHistory() {
        return history.stream().mapToInt(ChessMove::encode).toArray();
    }

    private void refreshStatus() {
        if (pos.legalMoves().isEmpty()) {
            status = pos.isInCheck(pos.whiteToMove) ? Status.CHECKMATE : Status.STALEMATE;
        } else if (pos.hasInsufficientMaterial()) {
            status = Status.DRAW_MATERIAL;
        } else if (seen.getOrDefault(pos.repetitionKey(), 0) >= 3) {
            status = Status.DRAW_REPETITION;
        } else if (pos.halfmoveClock >= 100) {
            status = Status.DRAW_FIFTY;
        } else {
            status = Status.PLAYING;
        }
    }
}
