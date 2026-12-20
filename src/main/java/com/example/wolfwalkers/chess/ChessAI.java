package com.example.wolfwalkers.chess;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * IA básica: negamax con poda alfa-beta, ordenación por capturas y evaluación de material + posición.
 * Pensada para no frenar el servidor: profundidad baja y un tope de nodos por jugada.
 */
public final class ChessAI {

    public enum Level {
        /** Casi aleatoria: mira solo capturas y jaques mates inmediatos. */
        NOVICE(1, 2_000, 120),
        /** Profundidad 2. */
        CASUAL(2, 8_000, 40),
        /** Profundidad 3. */
        SKILLED(3, 30_000, 0);

        final int depth, maxNodes, noise;

        Level(int depth, int maxNodes, int noise) {
            this.depth = depth;
            this.maxNodes = maxNodes;
            this.noise = noise;
        }
    }

    private static final int[] VALUE = {0, 100, 320, 330, 500, 900, 0};
    private static final int MATE = 100_000;

    // tablas de casillas (desde el punto de vista de las blancas, fila 0 = primera fila)
    private static final int[] PAWN_PST = {
            0, 0, 0, 0, 0, 0, 0, 0,
            5, 10, 10, -20, -20, 10, 10, 5,
            5, -5, -10, 0, 0, -10, -5, 5,
            0, 0, 0, 20, 20, 0, 0, 0,
            5, 5, 10, 25, 25, 10, 5, 5,
            10, 10, 20, 30, 30, 20, 10, 10,
            50, 50, 50, 50, 50, 50, 50, 50,
            0, 0, 0, 0, 0, 0, 0, 0};
    private static final int[] KNIGHT_PST = {
            -50, -40, -30, -30, -30, -30, -40, -50,
            -40, -20, 0, 5, 5, 0, -20, -40,
            -30, 5, 10, 15, 15, 10, 5, -30,
            -30, 0, 15, 20, 20, 15, 0, -30,
            -30, 5, 15, 20, 20, 15, 5, -30,
            -30, 0, 10, 15, 15, 10, 0, -30,
            -40, -20, 0, 0, 0, 0, -20, -40,
            -50, -40, -30, -30, -30, -30, -40, -50};

    private final Level level;
    private final Random rng;
    private int nodes;

    public ChessAI(Level level, Random rng) {
        this.level = level;
        this.rng = rng;
    }

    /** Elige una jugada, o {@code null} si no hay movimientos legales. */
    public ChessMove chooseMove(Position pos) {
        List<ChessMove> moves = new ArrayList<>(pos.legalMoves());
        if (moves.isEmpty()) return null;
        order(pos, moves);
        nodes = 0;
        ChessMove best = moves.get(0);
        int bestScore = Integer.MIN_VALUE;
        for (ChessMove m : moves) {
            Position n = pos.applyUnchecked(m);
            int score = -search(n, level.depth - 1, -MATE * 2, MATE * 2, 1);
            if (level.noise > 0) score += rng.nextInt(level.noise);
            if (score > bestScore) {
                bestScore = score;
                best = m;
            }
            if (nodes > level.maxNodes) break;
        }
        return best;
    }

    private int search(Position pos, int depth, int alpha, int beta, int ply) {
        nodes++;
        List<ChessMove> moves = pos.legalMoves();
        if (moves.isEmpty()) return pos.isInCheck(pos.whiteToMove) ? -MATE + ply : 0;
        if (depth <= 0 || nodes > level.maxNodes) return evaluate(pos);
        order(pos, moves);
        for (ChessMove m : moves) {
            int score = -search(pos.applyUnchecked(m), depth - 1, -beta, -alpha, ply + 1);
            if (score >= beta) return beta;
            if (score > alpha) alpha = score;
        }
        return alpha;
    }

    private static void order(Position pos, List<ChessMove> moves) {
        moves.sort(Comparator.comparingInt((ChessMove m) -> -moveHeuristic(pos, m)));
    }

    private static int moveHeuristic(Position pos, ChessMove m) {
        int score = 0;
        int victim = Math.abs(pos.board[m.to()]);
        if (victim != 0) score += 10 * VALUE[victim] - VALUE[Math.abs(pos.board[m.from()])];
        if (m.promo() != 0) score += VALUE[m.promo()];
        return score;
    }

    /** Evaluación desde el punto de vista del bando que mueve. */
    static int evaluate(Position pos) {
        int score = 0;
        for (int sq = 0; sq < 64; sq++) {
            int v = pos.board[sq];
            if (v == 0) continue;
            int t = Math.abs(v);
            boolean white = v > 0;
            int idx = white ? sq : (7 - (sq >> 3)) * 8 + (sq & 7);
            int s = VALUE[t];
            if (t == Position.PAWN) s += PAWN_PST[idx];
            else if (t == Position.KNIGHT) s += KNIGHT_PST[idx];
            score += white ? s : -s;
        }
        return pos.whiteToMove ? score : -score;
    }
}
