package com.example.wolfwalkers.chess;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Una posición de ajedrez con todas las reglas: movimiento de cada pieza, jaque, enroque, captura al paso y
 * promoción. Es Java puro (nada de Minecraft) para poder probarlo aparte con perft.
 *
 * <p>Tablero: {@code board[casilla]} vale 0 (vacío), +tipo (blanca) o -tipo (negra). Los tipos son
 * {@link #PAWN}…{@link #KING}.</p>
 */
public final class Position {
    public static final int PAWN = 1, KNIGHT = 2, BISHOP = 3, ROOK = 4, QUEEN = 5, KING = 6;
    /** Bits de derechos de enroque. */
    public static final int WK = 1, WQ = 2, BK = 4, BQ = 8;
    public static final String START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

    private static final int[] KN = {17, 15, 10, 6, -6, -10, -15, -17};
    private static final int[] DIAG = {9, 7, -7, -9};
    private static final int[] ORTH = {8, -8, 1, -1};

    public final int[] board = new int[64];
    public boolean whiteToMove = true;
    public int castling;
    /** Casilla "de paso" (a la que llegaría el peón que captura) o -1. */
    public int epSquare = -1;
    public int halfmoveClock;
    public int fullmove = 1;

    public static Position start() {
        return fromFen(START_FEN);
    }

    public Position copy() {
        Position p = new Position();
        System.arraycopy(board, 0, p.board, 0, 64);
        p.whiteToMove = whiteToMove;
        p.castling = castling;
        p.epSquare = epSquare;
        p.halfmoveClock = halfmoveClock;
        p.fullmove = fullmove;
        return p;
    }

    // ------------------------------------------------------------------ FEN

    public static Position fromFen(String fen) {
        Position p = new Position();
        String[] f = fen.trim().split("\\s+");
        String[] rows = f[0].split("/");
        if (rows.length != 8) throw new IllegalArgumentException("FEN inválido: " + fen);
        for (int r = 0; r < 8; r++) {
            int file = 0;
            for (char c : rows[7 - r].toCharArray()) {
                if (Character.isDigit(c)) {
                    file += c - '0';
                } else {
                    int t = " pnbrqk".indexOf(Character.toLowerCase(c));
                    if (t < 1 || file > 7) throw new IllegalArgumentException("FEN inválido: " + fen);
                    p.board[r * 8 + file++] = Character.isUpperCase(c) ? t : -t;
                }
            }
        }
        p.whiteToMove = f.length < 2 || f[1].equals("w");
        if (f.length > 2) {
            for (char c : f[2].toCharArray()) {
                switch (c) {
                    case 'K' -> p.castling |= WK;
                    case 'Q' -> p.castling |= WQ;
                    case 'k' -> p.castling |= BK;
                    case 'q' -> p.castling |= BQ;
                    default -> { }
                }
            }
        }
        if (f.length > 3 && !f[3].equals("-")) p.epSquare = ChessMove.parseSquare(f[3]);
        if (f.length > 4) p.halfmoveClock = Integer.parseInt(f[4]);
        if (f.length > 5) p.fullmove = Integer.parseInt(f[5]);
        return p;
    }

    public String toFen() {
        StringBuilder sb = new StringBuilder();
        for (int r = 7; r >= 0; r--) {
            int empty = 0;
            for (int file = 0; file < 8; file++) {
                int v = board[r * 8 + file];
                if (v == 0) {
                    empty++;
                } else {
                    if (empty > 0) { sb.append(empty); empty = 0; }
                    char c = " pnbrqk".charAt(Math.abs(v));
                    sb.append(v > 0 ? Character.toUpperCase(c) : c);
                }
            }
            if (empty > 0) sb.append(empty);
            if (r > 0) sb.append('/');
        }
        sb.append(whiteToMove ? " w " : " b ");
        if (castling == 0) sb.append('-');
        if ((castling & WK) != 0) sb.append('K');
        if ((castling & WQ) != 0) sb.append('Q');
        if ((castling & BK) != 0) sb.append('k');
        if ((castling & BQ) != 0) sb.append('q');
        sb.append(' ').append(epSquare < 0 ? "-" : ChessMove.squareName(epSquare));
        sb.append(' ').append(halfmoveClock).append(' ').append(fullmove);
        return sb.toString();
    }

    /** Clave para detectar repeticiones: tablero, turno, enroques y captura al paso posible. */
    public String repetitionKey() {
        String[] f = toFen().split(" ");
        return f[0] + ' ' + f[1] + ' ' + f[2] + ' ' + (epCaptureAvailable() ? f[3] : "-");
    }

    private boolean epCaptureAvailable() {
        if (epSquare < 0) return false;
        for (ChessMove m : pseudoMoves()) {
            if (m.to() == epSquare && Math.abs(board[m.from()]) == PAWN && (m.from() & 7) != (m.to() & 7)) {
                Position n = applyUnchecked(m);
                if (!n.isInCheck(whiteToMove)) return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------- ataques

    public int kingSquare(boolean white) {
        int k = white ? KING : -KING;
        for (int i = 0; i < 64; i++) if (board[i] == k) return i;
        return -1;
    }

    public boolean isInCheck(boolean white) {
        int k = kingSquare(white);
        return k >= 0 && isAttacked(k, !white);
    }

    /** ¿La casilla {@code sq} está atacada por alguna pieza del bando indicado? */
    public boolean isAttacked(int sq, boolean byWhite) {
        int s = byWhite ? 1 : -1;
        int r = sq >> 3, f = sq & 7;
        // peones: una blanca ataca hacia arriba, así que el atacante está una fila por debajo
        int pr = byWhite ? r - 1 : r + 1;
        if (pr >= 0 && pr < 8) {
            if (f > 0 && board[pr * 8 + f - 1] == s * PAWN) return true;
            if (f < 7 && board[pr * 8 + f + 1] == s * PAWN) return true;
        }
        for (int d : KN) {
            int t = sq + d;
            if (t >= 0 && t < 64 && Math.abs((t & 7) - f) <= 2 && Math.abs((t >> 3) - r) <= 2
                    && board[t] == s * KNIGHT) return true;
        }
        for (int dr = -1; dr <= 1; dr++) {
            for (int df = -1; df <= 1; df++) {
                if (dr == 0 && df == 0) continue;
                int rr = r + dr, ff = f + df;
                if (rr >= 0 && rr < 8 && ff >= 0 && ff < 8 && board[rr * 8 + ff] == s * KING) return true;
                // deslizantes en esa dirección
                int x = rr, y = ff;
                boolean diag = dr != 0 && df != 0;
                while (x >= 0 && x < 8 && y >= 0 && y < 8) {
                    int v = board[x * 8 + y];
                    if (v != 0) {
                        if (v * s > 0) {
                            int t = Math.abs(v);
                            if (t == QUEEN || (diag && t == BISHOP) || (!diag && t == ROOK)) return true;
                        }
                        break;
                    }
                    x += dr;
                    y += df;
                }
            }
        }
        return false;
    }

    // ----------------------------------------------------------- movimientos

    /** Movimientos pseudolegales (pueden dejar al propio rey en jaque). */
    private List<ChessMove> pseudoMoves() {
        List<ChessMove> out = new ArrayList<>(48);
        int s = whiteToMove ? 1 : -1;
        for (int sq = 0; sq < 64; sq++) {
            int v = board[sq];
            if (v * s <= 0) continue;
            int r = sq >> 3, f = sq & 7;
            switch (Math.abs(v)) {
                case PAWN -> {
                    int dir = s, startRow = whiteToMove ? 1 : 6, lastRow = whiteToMove ? 7 : 0;
                    int one = sq + 8 * dir;
                    if (one >= 0 && one < 64 && board[one] == 0) {
                        addPawn(out, sq, one, (one >> 3) == lastRow);
                        int two = sq + 16 * dir;
                        if (r == startRow && board[two] == 0) out.add(new ChessMove(sq, two));
                    }
                    for (int df = -1; df <= 1; df += 2) {
                        int nf = f + df;
                        if (nf < 0 || nf > 7) continue;
                        int t = sq + 8 * dir + df;
                        if (t < 0 || t > 63) continue;
                        if (board[t] * s < 0) addPawn(out, sq, t, (t >> 3) == lastRow);
                        else if (t == epSquare && board[t] == 0) out.add(new ChessMove(sq, t));
                    }
                }
                case KNIGHT -> {
                    for (int d : KN) {
                        int t = sq + d;
                        if (t >= 0 && t < 64 && Math.abs((t & 7) - f) <= 2 && Math.abs((t >> 3) - r) <= 2
                                && board[t] * s <= 0) out.add(new ChessMove(sq, t));
                    }
                }
                case BISHOP -> slide(out, sq, DIAG, s);
                case ROOK -> slide(out, sq, ORTH, s);
                case QUEEN -> { slide(out, sq, DIAG, s); slide(out, sq, ORTH, s); }
                case KING -> {
                    for (int dr = -1; dr <= 1; dr++) {
                        for (int df = -1; df <= 1; df++) {
                            if (dr == 0 && df == 0) continue;
                            int rr = r + dr, ff = f + df;
                            if (rr < 0 || rr > 7 || ff < 0 || ff > 7) continue;
                            if (board[rr * 8 + ff] * s <= 0) out.add(new ChessMove(sq, rr * 8 + ff));
                        }
                    }
                    addCastling(out, sq);
                }
                default -> { }
            }
        }
        return out;
    }

    private void addCastling(List<ChessMove> out, int sq) {
        boolean w = whiteToMove;
        int home = w ? 4 : 60;
        if (sq != home || isAttacked(home, !w)) return;
        int kSide = w ? WK : BK, qSide = w ? WQ : BQ;
        int rook = w ? ROOK : -ROOK;
        if ((castling & kSide) != 0 && board[home + 3] == rook && board[home + 1] == 0 && board[home + 2] == 0
                && !isAttacked(home + 1, !w) && !isAttacked(home + 2, !w)) {
            out.add(new ChessMove(home, home + 2));
        }
        if ((castling & qSide) != 0 && board[home - 4] == rook && board[home - 1] == 0 && board[home - 2] == 0
                && board[home - 3] == 0 && !isAttacked(home - 1, !w) && !isAttacked(home - 2, !w)) {
            out.add(new ChessMove(home, home - 2));
        }
    }

    private void addPawn(List<ChessMove> out, int from, int to, boolean promotes) {
        if (promotes) {
            out.add(new ChessMove(from, to, QUEEN));
            out.add(new ChessMove(from, to, ROOK));
            out.add(new ChessMove(from, to, BISHOP));
            out.add(new ChessMove(from, to, KNIGHT));
        } else {
            out.add(new ChessMove(from, to));
        }
    }

    private void slide(List<ChessMove> out, int sq, int[] dirs, int s) {
        int r = sq >> 3, f = sq & 7;
        for (int d : dirs) {
            int dr = d == 8 || d == 9 || d == 7 ? 1 : d == -8 || d == -9 || d == -7 ? -1 : 0;
            int df = d == 1 || d == 9 || d == -7 ? 1 : d == -1 || d == -9 || d == 7 ? -1 : 0;
            int x = r + dr, y = f + df;
            while (x >= 0 && x < 8 && y >= 0 && y < 8) {
                int t = x * 8 + y;
                if (board[t] * s > 0) break;
                out.add(new ChessMove(sq, t));
                if (board[t] != 0) break;
                x += dr;
                y += df;
            }
        }
    }

    /** Todos los movimientos legales del bando que mueve. */
    public List<ChessMove> legalMoves() {
        List<ChessMove> legal = new ArrayList<>(40);
        for (ChessMove m : pseudoMoves()) {
            if (!applyUnchecked(m).isInCheck(whiteToMove)) legal.add(m);
        }
        return legal;
    }

    public List<ChessMove> legalMovesFrom(int from) {
        List<ChessMove> l = new ArrayList<>();
        for (ChessMove m : legalMoves()) if (m.from() == from) l.add(m);
        return l;
    }

    /** Devuelve el movimiento legal equivalente (completando la promoción a dama si falta) o {@code null}. */
    public ChessMove findLegal(int from, int to, int promo) {
        ChessMove fallback = null;
        for (ChessMove m : legalMoves()) {
            if (m.from() != from || m.to() != to) continue;
            if (m.promo() == promo) return m;
            if (m.promo() == QUEEN) fallback = m;
        }
        return promo == 0 ? fallback : null;
    }

    public boolean isLegal(ChessMove m) {
        return legalMoves().contains(m);
    }

    /** ¿Este movimiento es una promoción (para que la interfaz pregunte a qué pieza)? */
    public boolean isPromotion(int from, int to) {
        return Math.abs(board[from]) == PAWN && ((to >> 3) == 7 || (to >> 3) == 0);
    }

    public boolean isCapture(ChessMove m) {
        return board[m.to()] != 0 || (Math.abs(board[m.from()]) == PAWN && m.to() == epSquare);
    }

    /** Aplica un movimiento ya validado y devuelve la nueva posición. */
    public Position apply(ChessMove m) {
        if (!isLegal(m)) throw new IllegalArgumentException("Movimiento ilegal: " + m);
        return applyUnchecked(m);
    }

    Position applyUnchecked(ChessMove m) {
        Position p = copy();
        int piece = p.board[m.from()];
        int type = Math.abs(piece);
        int s = piece > 0 ? 1 : -1;
        boolean capture = p.board[m.to()] != 0;
        p.board[m.from()] = 0;
        if (type == PAWN) {
            if (m.to() == epSquare && !capture) {
                p.board[m.to() - 8 * s] = 0; // captura al paso: el peón capturado queda detrás
                capture = true;
            }
            p.board[m.to()] = m.promo() != 0 ? s * m.promo() : piece;
        } else {
            p.board[m.to()] = piece;
        }
        if (type == KING && Math.abs(m.to() - m.from()) == 2) {
            int row = m.from() & ~7;
            if (m.to() > m.from()) { p.board[row + 7] = 0; p.board[row + 5] = s * ROOK; }
            else { p.board[row] = 0; p.board[row + 3] = s * ROOK; }
        }
        // derechos de enroque: se pierden al mover rey/torre o al capturar una torre en su casilla
        if (type == KING) p.castling &= s > 0 ? ~(WK | WQ) : ~(BK | BQ);
        p.castling &= rookMask(m.from()) & rookMask(m.to());
        p.epSquare = (type == PAWN && Math.abs(m.to() - m.from()) == 16) ? (m.from() + m.to()) / 2 : -1;
        p.halfmoveClock = (type == PAWN || capture) ? 0 : halfmoveClock + 1;
        if (!whiteToMove) p.fullmove++;
        p.whiteToMove = !whiteToMove;
        return p;
    }

    private static int rookMask(int sq) {
        return switch (sq) {
            case 0 -> ~WQ;
            case 7 -> ~WK;
            case 56 -> ~BQ;
            case 63 -> ~BK;
            default -> ~0;
        };
    }

    // --------------------------------------------------------------- estado

    public boolean hasInsufficientMaterial() {
        int minors = 0, bishopsW = 0, bishopsB = 0, knights = 0;
        for (int i = 0; i < 64; i++) {
            int t = Math.abs(board[i]);
            if (t == 0 || t == KING) continue;
            if (t == PAWN || t == ROOK || t == QUEEN) return false;
            minors++;
            if (t == KNIGHT) knights++;
            else if (((i >> 3) + (i & 7)) % 2 == 0) bishopsB++; else bishopsW++;
        }
        if (minors <= 1) return true;
        return knights == 0 && (bishopsW == 0 || bishopsB == 0); // alfiles todos del mismo color
    }

    @Override
    public String toString() {
        return toFen() + "\n" + Arrays.toString(board);
    }
}
