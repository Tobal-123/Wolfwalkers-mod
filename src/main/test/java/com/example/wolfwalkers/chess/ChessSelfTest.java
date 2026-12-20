package com.example.wolfwalkers.chess;

import java.util.List;
import java.util.Random;

/** Verificación del motor sin dependencias: {@code java ChessSelfTest} tras compilar. Sale con código 1 si algo falla. */
public final class ChessSelfTest {
    static int failures;

    static long perft(Position p, int depth) {
        if (depth == 0) return 1;
        long n = 0;
        for (ChessMove m : p.legalMoves()) n += perft(p.applyUnchecked(m), depth - 1);
        return n;
    }

    static void perftCase(String name, String fen, int depth, long expected) {
        long got = perft(Position.fromFen(fen), depth);
        check(name + " perft(" + depth + ") = " + expected, got == expected, "obtenido " + got);
    }

    static void check(String what, boolean ok, String extra) {
        System.out.println((ok ? "OK    " : "FALLA ") + what + (ok ? "" : "  -> " + extra));
        if (!ok) failures++;
    }

    static ChessGame play(String... moves) {
        ChessGame g = new ChessGame();
        for (String s : moves) {
            int promo = s.length() > 4 ? " pnbrqk".indexOf(s.charAt(4)) : 0;
            boolean ok = g.play(ChessMove.parseSquare(s.substring(0, 2)), ChessMove.parseSquare(s.substring(2, 4)), promo);
            if (!ok) throw new IllegalStateException("movimiento rechazado: " + s);
        }
        return g;
    }

    public static void main(String[] args) {
        // Posiciones de referencia del Chess Programming Wiki
        perftCase("posición inicial", Position.START_FEN, 4, 197_281);
        perftCase("Kiwipete (enroques, al paso, clavadas)", "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1", 3, 97_862);
        perftCase("posición 3 (al paso y finales)", "8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1", 4, 43_238);
        perftCase("posición 4 (promociones y jaque)", "r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1", 3, 9_467);
        perftCase("posición 5", "rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8", 3, 62_379);

        // Mate del pastor
        ChessGame g = play("e2e4", "e7e5", "d1h5", "b8c6", "f1c4", "g8f6", "h5f7");
        check("mate del pastor", g.status() == ChessGame.Status.CHECKMATE && g.whiteWon(), g.status().toString());
        check("tras el mate no se puede mover", !g.play(ChessMove.parseSquare("a7"), ChessMove.parseSquare("a6"), 0), "");

        // Ahogado
        ChessGame st = new ChessGame("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1");
        check("ahogado = tablas", st.status() == ChessGame.Status.STALEMATE && st.isDraw(), st.status().toString());

        // Movimientos ilegales
        ChessGame il = new ChessGame();
        check("peón no salta tres casillas", !il.play(ChessMove.parseSquare("e2"), ChessMove.parseSquare("e5"), 0), "");
        check("no se mueve pieza del rival", !il.play(ChessMove.parseSquare("e7"), ChessMove.parseSquare("e5"), 0), "");
        check("caballo no se mueve como alfil", !il.play(ChessMove.parseSquare("b1"), ChessMove.parseSquare("d3"), 0), "");
        check("el estado no cambió tras ilegales", il.history().isEmpty() && il.whiteToMove(), "");

        // Clavada: el caballo clavado no puede moverse
        Position pin = Position.fromFen("4k3/8/8/8/4r3/8/4N3/4K3 w - - 0 1");
        check("pieza clavada no se mueve", pin.legalMovesFrom(ChessMove.parseSquare("e2")).isEmpty(), "");

        // Enroque: legal, y prohibido pasando por casilla atacada o con el rey en jaque
        Position c1 = Position.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1");
        check("enroque corto y largo disponibles", c1.isLegal(new ChessMove(4, 6)) && c1.isLegal(new ChessMove(4, 2)), "");
        Position c2 = Position.fromFen("r3k2r/8/8/8/8/5r2/8/R3K2R w KQkq - 0 1");
        check("no se enroca cruzando casilla atacada (f1)", !c2.isLegal(new ChessMove(4, 6)) && c2.isLegal(new ChessMove(4, 2)), "");
        Position c3 = Position.fromFen("r3k2r/8/8/8/8/4r3/8/R3K2R w KQkq - 0 1");
        check("no se enroca en jaque", !c3.isLegal(new ChessMove(4, 6)) && !c3.isLegal(new ChessMove(4, 2)), "");
        Position c4 = c1.apply(new ChessMove(4, 6));
        check("el enroque mueve la torre", c4.board[5] == Position.ROOK && c4.board[7] == 0 && c4.board[6] == Position.KING, "");
        Position c5 = c1.apply(new ChessMove(7, 6)).apply(new ChessMove(60, 59));
        check("mover la torre pierde el derecho", (c5.castling & Position.WK) == 0 && (c5.castling & Position.WQ) != 0, "");

        // Captura al paso
        ChessGame ep = play("e2e4", "a7a6", "e4e5", "d7d5");
        check("al paso disponible justo después", ep.position().epSquare == ChessMove.parseSquare("d6"), "");
        check("al paso se ejecuta", ep.play(ChessMove.parseSquare("e5"), ChessMove.parseSquare("d6"), 0)
                && ep.position().board[ChessMove.parseSquare("d5")] == 0, "");
        ChessGame ep2 = play("e2e4", "a7a6", "e4e5", "d7d5", "h2h3", "a6a5");
        check("al paso caduca un turno después", !ep2.play(ChessMove.parseSquare("e5"), ChessMove.parseSquare("d6"), 0), "");

        // Promoción
        Position pr = Position.fromFen("8/P6k/8/8/8/8/8/K7 w - - 0 1");
        check("promoción ofrece 4 piezas", pr.legalMovesFrom(ChessMove.parseSquare("a7")).size() == 4, "");
        ChessGame pg = new ChessGame("8/P6k/8/8/8/8/8/K7 w - - 0 1");
        pg.play(ChessMove.parseSquare("a7"), ChessMove.parseSquare("a8"), Position.KNIGHT);
        check("subpromoción a caballo", pg.position().board[56] == Position.KNIGHT, "");
        ChessGame pg2 = new ChessGame("8/P6k/8/8/8/8/8/K7 w - - 0 1");
        pg2.play(ChessMove.parseSquare("a7"), ChessMove.parseSquare("a8"), 0);
        check("sin elegir, corona a dama", pg2.position().board[56] == Position.QUEEN, "");

        // Tablas
        check("rey contra rey = material insuficiente", new ChessGame("8/8/4k3/8/8/3K4/8/8 w - - 0 1").status() == ChessGame.Status.DRAW_MATERIAL, "");
        check("rey y caballo contra rey = tablas", new ChessGame("8/8/4k3/8/8/3K4/8/N7 w - - 0 1").status() == ChessGame.Status.DRAW_MATERIAL, "");
        check("rey y torre contra rey sigue", new ChessGame("8/8/4k3/8/8/3K4/8/R7 w - - 0 1").status() == ChessGame.Status.PLAYING, "");
        ChessGame rep = play("g1f3", "g8f6", "f3g1", "f6g8", "g1f3", "g8f6", "f3g1", "f6g8");
        check("triple repetición = tablas", rep.status() == ChessGame.Status.DRAW_REPETITION, rep.status().toString());
        check("regla de los 50 movimientos", new ChessGame("8/8/4k3/8/8/3K4/8/R7 w - - 100 80").status() == ChessGame.Status.DRAW_FIFTY, "");

        // Reiniciar, guardar y restaurar
        ChessGame sv = play("e2e4", "e7e5", "g1f3");
        ChessGame back = ChessGame.restore(sv.startFen(), sv.encodedHistory());
        check("guardar/restaurar conserva la posición", back.position().toFen().equals(sv.position().toFen()), "");
        sv.reset();
        check("reiniciar vuelve al inicio", sv.position().toFen().equals(Position.START_FEN) && sv.history().isEmpty(), "");

        // IA: juega siempre legal, encuentra mate en 1 y no regala la dama
        Random rnd = new Random(7);
        boolean allLegal = true;
        for (ChessAI.Level lv : ChessAI.Level.values()) {
            ChessGame ag = new ChessGame();
            ChessAI ai = new ChessAI(lv, rnd);
            for (int i = 0; i < 60 && !ag.isOver(); i++) {
                ChessMove m = ai.chooseMove(ag.position());
                if (m == null || !ag.play(m)) { allLegal = false; break; }
            }
        }
        check("la IA (3 niveles) solo juega movimientos legales", allLegal, "");
        ChessMove mate = new ChessAI(ChessAI.Level.SKILLED, rnd).chooseMove(Position.fromFen("6k1/5ppp/8/8/8/8/8/R3K3 w - - 0 1"));
        check("la IA encuentra el mate en 1 (Ta8#)", mate != null && mate.toString().equals("a1a8"), String.valueOf(mate));
        ChessMove cap = new ChessAI(ChessAI.Level.CASUAL, rnd).chooseMove(Position.fromFen("4k3/8/8/3q4/8/8/8/3RK3 w - - 0 1"));
        check("la IA captura la dama indefensa", cap != null && cap.toString().equals("d1d5"), String.valueOf(cap));

        long t = System.nanoTime();
        ChessAI slow = new ChessAI(ChessAI.Level.SKILLED, rnd);
        for (int i = 0; i < 5; i++) slow.chooseMove(Position.fromFen("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1"));
        long ms = (System.nanoTime() - t) / 5_000_000;
        check("IA nivel máximo en posición compleja: " + ms + " ms/jugada (< 500)", ms < 500, ms + " ms");

        System.out.println(failures == 0 ? "\nTODO CORRECTO" : "\nFALLOS: " + failures);
        System.exit(failures == 0 ? 0 : 1);
    }
}
