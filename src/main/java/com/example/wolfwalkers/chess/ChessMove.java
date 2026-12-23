package com.example.wolfwalkers.chess;

/**
 * Un movimiento de ajedrez. Las casillas van de 0 (a1) a 63 (h8): {@code casilla = fila * 8 + columna},
 * con la fila 0 en el lado de las blancas. {@code promo} es 0 o el tipo de pieza a la que corona el peón
 * ({@link Position#KNIGHT}, {@link Position#BISHOP}, {@link Position#ROOK}, {@link Position#QUEEN}).
 * Es un record: no depende de Minecraft y se puede enviar por red como tres enteros.
 */
public record ChessMove(int from, int to, int promo) {

    public ChessMove(int from, int to) {
        this(from, to, 0);
    }

    /** Codifica en 16 bits para los paquetes de red y el guardado. */
    public int encode() {
        return from | (to << 6) | (promo << 12);
    }

    public static ChessMove decode(int v) {
        return new ChessMove(v & 63, (v >> 6) & 63, (v >> 12) & 7);
    }

    public static String squareName(int sq) {
        return "" + (char) ('a' + (sq & 7)) + (char) ('1' + (sq >> 3));
    }

    public static int parseSquare(String s) {
        return (s.charAt(1) - '1') * 8 + (s.charAt(0) - 'a');
    }

    /** Notación de coordenadas, p. ej. {@code e2e4} o {@code e7e8q}. */
    @Override
    public String toString() {
        String p = promo == 0 ? "" : String.valueOf(" pnbrqk".charAt(promo));
        return squareName(from) + squareName(to) + p;
    }
}
