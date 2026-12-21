package com.example.wolfwalkers.client;

import com.example.wolfwalkers.chess.ChessGame;
import com.example.wolfwalkers.chess.ChessMove;
import com.example.wolfwalkers.chess.Position;
import com.example.wolfwalkers.network.ChessActionPacket;
import com.example.wolfwalkers.network.ChessStatePacket;
import com.example.wolfwalkers.network.ModNetwork;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * La interfaz del tablero. Solo dibuja y envía clics: la partida real está en el servidor (ChessBoardBlockEntity).
 * La pantalla reconstruye la misma partida con el motor para poder resaltar los movimientos legales sin preguntar.
 * Cerrar (Esc o «Cerrar») no pierde la partida, que sigue guardada en el bloque.
 */
public class ChessScreen extends Screen {
    private static final ResourceLocation PIECES = new ResourceLocation("wolfwalkers", "textures/gui/chess_pieces.png");
    private static final int LIGHT = 0xFFE8D3A8, DARK = 0xFF9C7248;
    private static final long ANIM_MS = 240L;
    private static final int PANEL_W = 132, BTN_H = 16, GAP = 2;

    private final BlockPos pos;
    private ChessGame game;
    private int mode, aiLevel;
    private boolean humanWhite;
    private boolean wolfWhite = true, locked;
    private String opponent = "";

    private int selected = -1;
    private List<ChessMove> targets = List.of();
    private int promoFrom = -1, promoTo = -1;

    private ChessMove animMove;
    private int animPiece;
    private long animStart;

    private int cell, boardX, boardY;
    private Button bReset, bResign, bDraw, bMode, bLevel, bSwap, bRelease, bCultures;

    private ChessScreen(ChessStatePacket m) {
        super(Component.translatable("block.wolfwalkers.chess_board"));
        this.pos = m.pos;
        load(m);
    }

    private void load(ChessStatePacket m) {
        this.game = ChessGame.restore(m.startFen, m.moves, m.result, m.whiteWon);
        this.mode = m.mode;
        this.aiLevel = m.aiLevel;
        this.humanWhite = m.humanWhite;
        this.wolfWhite = m.wolfWhite;
        this.locked = m.locked;
        this.opponent = m.opponent;
    }

    public static void receive(ChessStatePacket m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof ChessScreen s && s.pos.equals(m.pos)) {
            s.update(m);
        } else if (m.open && mc.screen == null) {
            mc.setScreen(new ChessScreen(m));
        }
    }

    private void update(ChessStatePacket m) {
        List<ChessMove> before = game.history();
        ChessGame old = game;
        load(m);
        List<ChessMove> after = game.history();
        // una jugada nueva sobre la misma partida: se anima (pieza que se desliza); cualquier otro cambio, de golpe
        if (after.size() == before.size() + 1 && after.subList(0, before.size()).equals(before)) {
            animMove = after.get(after.size() - 1);
            animPiece = old.position().board[animMove.from()];
            animStart = Util.getMillis();
        } else {
            animMove = null;
        }
        clearSelection();
        refreshButtons();
    }

    // ------------------------------------------------------------------ layout
    @Override
    protected void init() {
        cell = Math.max(16, Math.min(30, (this.height - 16) / 8));
        int total = cell * 8 + 12 + PANEL_W;
        boardX = (this.width - total) / 2;
        boardY = (this.height - cell * 8) / 2;
        int x = boardX + cell * 8 + 12;
        int y = boardY + 64;
        bReset = addRenderableWidget(button(x, y, b -> send(ChessActionPacket.simple(pos, ChessActionPacket.RESET, 0)))); y += BTN_H + GAP;
        bResign = addRenderableWidget(button(x, y, b -> send(ChessActionPacket.simple(pos, ChessActionPacket.RESIGN, 0)))); y += BTN_H + GAP;
        bDraw = addRenderableWidget(button(x, y, b -> send(ChessActionPacket.simple(pos, ChessActionPacket.DRAW, 0)))); y += BTN_H + GAP;
        bMode = addRenderableWidget(button(x, y, b -> send(locked ? ChessActionPacket.simple(pos, ChessActionPacket.END, 0) : ChessActionPacket.simple(pos, ChessActionPacket.MODE, mode + 1)))); y += BTN_H + GAP;
        bLevel = addRenderableWidget(button(x, y, b -> send(ChessActionPacket.simple(pos, ChessActionPacket.LEVEL, aiLevel + 1)))); y += BTN_H + GAP;
        bSwap = addRenderableWidget(button(x, y, b -> send(ChessActionPacket.simple(pos, ChessActionPacket.SWAP, 0)))); y += BTN_H + GAP;
        bRelease = addRenderableWidget(button(x, y, b -> send(ChessActionPacket.simple(pos, ChessActionPacket.RELEASE, 0)))); y += BTN_H + GAP;
        bCultures = addRenderableWidget(button(x, y, b -> send(ChessActionPacket.simple(pos, ChessActionPacket.CULTURES, 0)))); y += BTN_H + GAP;
        addRenderableWidget(Button.builder(Component.translatable("screen.wolfwalkers.chess.close"), b -> onClose())
                .bounds(x, y, PANEL_W, BTN_H).build());
        refreshButtons();
    }

    private Button button(int x, int y, Button.OnPress press) {
        return Button.builder(Component.empty(), press).bounds(x, y, PANEL_W, BTN_H).build();
    }

    private void refreshButtons() {
        if (bReset == null) return;
        bReset.setMessage(Component.translatable("screen.wolfwalkers.chess.reset"));
        bResign.setMessage(Component.translatable("screen.wolfwalkers.chess.resign"));
        bDraw.setMessage(Component.translatable("screen.wolfwalkers.chess.draw"));
        // contra un aldeano el modo y el nivel no se eligen: el botón de modo pasa a "terminar el desafío"
        bMode.setMessage(Component.translatable(locked ? "screen.wolfwalkers.chess.end" : "screen.wolfwalkers.chess.mode." + mode));
        bMode.active = true;
        bLevel.setMessage(Component.translatable("screen.wolfwalkers.chess.level." + aiLevel));
        bLevel.active = !locked;
        bCultures.setMessage(Component.translatable("screen.wolfwalkers.chess.cultures"));
        bCultures.visible = !locked;
        bSwap.setMessage(Component.translatable("screen.wolfwalkers.chess.swap"));
        bRelease.setMessage(Component.translatable("screen.wolfwalkers.chess.release"));
        bResign.active = !game.isOver() && mode != 2;
        bDraw.active = !game.isOver() && !game.history().isEmpty() && mode != 2;
        bLevel.visible = mode != 0;
        bSwap.visible = mode == 1;
        bRelease.visible = mode == 0;
    }

    private void send(Object packet) {
        ModNetwork.CHANNEL.sendToServer(packet);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ----------------------------------------------------------------- tablero
    private boolean flipped() {
        return mode == 1 && !humanWhite;
    }

    private int squareX(int sq) {
        int file = sq & 7;
        return boardX + (flipped() ? 7 - file : file) * cell;
    }

    private int squareY(int sq) {
        int rank = sq >> 3;
        return boardY + (flipped() ? rank : 7 - rank) * cell;
    }

    private int squareAt(double mx, double my) {
        int cx = (int) Math.floor((mx - boardX) / cell), cy = (int) Math.floor((my - boardY) / cell);
        if (cx < 0 || cx > 7 || cy < 0 || cy > 7) return -1;
        int file = flipped() ? 7 - cx : cx;
        int rank = flipped() ? cy : 7 - cy;
        return rank * 8 + file;
    }

    private boolean mayPlay() {
        if (game.isOver() || mode == 2) return false;
        return mode != 1 || game.whiteToMove() == humanWhite;
    }

    private void clearSelection() {
        selected = -1;
        targets = List.of();
        promoFrom = promoTo = -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (button != 0) return false;
        if (promoFrom >= 0) return clickPromotion(mx, my);
        int sq = squareAt(mx, my);
        if (sq < 0 || !mayPlay()) return false;
        if (selected >= 0) {
            for (ChessMove m : targets) {
                if (m.to() == sq) {
                    if (game.position().isPromotion(selected, sq)) {
                        promoFrom = selected;
                        promoTo = sq;
                        return true;
                    }
                    send(ChessActionPacket.move(pos, selected, sq, 0));
                    clearSelection();
                    return true;
                }
            }
        }
        int piece = game.position().board[sq];
        boolean own = piece != 0 && (piece > 0) == game.whiteToMove();
        if (own && sq != selected) {
            selected = sq;
            targets = game.legalMovesFrom(sq);
        } else {
            clearSelection();
        }
        return true;
    }

    private static final int[] PROMOS = {Position.QUEEN, Position.ROOK, Position.BISHOP, Position.KNIGHT};

    private boolean clickPromotion(double mx, double my) {
        int x0 = boardX + cell * 2, y0 = boardY + cell * 3 + cell / 2;
        for (int i = 0; i < 4; i++) {
            int x = x0 + i * cell;
            if (mx >= x && mx < x + cell && my >= y0 && my < y0 + cell) {
                send(ChessActionPacket.move(pos, promoFrom, promoTo, PROMOS[i]));
                clearSelection();
                return true;
            }
        }
        clearSelection();   // clic fuera: se cancela la elección
        return true;
    }

    // ---------------------------------------------------------------- dibujo
    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        this.renderBackground(g);
        int size = cell * 8;
        g.fill(boardX - 3, boardY - 3, boardX + size + 3, boardY + size + 3, 0xFF3B2A1A);

        List<ChessMove> hist = game.history();
        ChessMove last = hist.isEmpty() ? null : hist.get(hist.size() - 1);
        int kingInCheck = game.inCheck() ? game.position().kingSquare(game.whiteToMove()) : -1;

        long now = Util.getMillis();
        boolean animating = animMove != null && now - animStart < ANIM_MS;
        if (!animating) animMove = null;

        for (int sq = 0; sq < 64; sq++) {
            int x = squareX(sq), y = squareY(sq);
            boolean light = ((sq >> 3) + (sq & 7)) % 2 == 1;
            g.fill(x, y, x + cell, y + cell, light ? LIGHT : DARK);
            if (last != null && (sq == last.from() || sq == last.to())) g.fill(x, y, x + cell, y + cell, 0x66E8D630);
            if (sq == kingInCheck) g.fill(x, y, x + cell, y + cell, 0x99D03030);
            if (sq == selected) g.fill(x, y, x + cell, y + cell, 0x8850C850);
        }
        // coordenadas
        for (int i = 0; i < 8; i++) {
            int file = flipped() ? 7 - i : i;
            g.drawString(font, String.valueOf((char) ('a' + file)), boardX + i * cell + cell - 7, boardY + size - 9, 0xFF3B2A1A, false);
        }
        // piezas
        for (int sq = 0; sq < 64; sq++) {
            int piece = game.position().board[sq];
            if (piece == 0 || (animating && sq == animMove.to())) continue;
            drawPiece(g, piece, squareX(sq), squareY(sq), cell);
        }
        // movimientos legales
        for (ChessMove m : targets) {
            int x = squareX(m.to()), y = squareY(m.to());
            boolean capture = game.position().isCapture(m);
            int c = capture ? 0xAAD03030 : 0xAA2E7D32;
            int d = capture ? cell / 3 : cell / 5;
            g.fill(x + cell / 2 - d, y + cell / 2 - d, x + cell / 2 + d, y + cell / 2 + d, c);
        }
        // pieza en movimiento
        if (animating) {
            float t = (now - animStart) / (float) ANIM_MS;
            t = t * t * (3 - 2 * t);
            int fx = squareX(animMove.from()), fy = squareY(animMove.from());
            int tx = squareX(animMove.to()), ty = squareY(animMove.to());
            int arc = (int) (Math.sin(t * Math.PI) * cell * 0.15F);   // un saltito: la pieza "se levanta"
            drawPiece(g, animPiece, fx + Math.round((tx - fx) * t), fy + Math.round((ty - fy) * t) - arc, cell);
        }
        if (promoFrom >= 0) drawPromotion(g);

        drawPanel(g);
        super.render(g, mx, my, partial);

        // nombre de la pieza bajo el ratón (cada cultura tiene el suyo)
        int sq = promoFrom >= 0 ? -1 : squareAt(mx, my);
        if (sq >= 0 && game.position().board[sq] != 0) {
            g.renderTooltip(font, pieceName(game.position().board[sq]), mx, my);
        }
    }

    private void drawPromotion(GuiGraphics g) {
        boolean white = game.whiteToMove();
        int x0 = boardX + cell * 2, y0 = boardY + cell * 3 + cell / 2;
        g.fill(x0 - 4, y0 - 4, x0 + cell * 4 + 4, y0 + cell + 4, 0xEE20140A);
        for (int i = 0; i < 4; i++) {
            g.fill(x0 + i * cell, y0, x0 + (i + 1) * cell, y0 + cell, i % 2 == 0 ? LIGHT : DARK);
            drawPiece(g, white ? PROMOS[i] : -PROMOS[i], x0 + i * cell, y0, cell);
        }
        g.drawCenteredString(font, Component.translatable("screen.wolfwalkers.chess.promote"),
                boardX + cell * 4, y0 - 14, 0xFFFFFFFF);
    }

    private void drawPanel(GuiGraphics g) {
        int x = boardX + cell * 8 + 12;
        g.drawString(font, this.title, x, boardY, 0xFFFFE9B0, true);
        if (locked && !opponent.isEmpty()) {
            Component versus = Component.translatable("screen.wolfwalkers.chess.versus", opponent,
                    Component.translatable("screen.wolfwalkers.chess.skill." + aiLevel));
            g.drawString(font, font.split(versus, PANEL_W).get(0), x, boardY + 12, 0xFFB8E6B8, false);
        }
        Component status;
        int color = 0xFFFFFFFF;
        if (game.isOver()) {
            color = 0xFFFFD060;
            status = switch (game.status()) {
                case CHECKMATE -> Component.translatable("screen.wolfwalkers.chess.checkmate", sideName(game.whiteWon()));
                case RESIGNED -> Component.translatable("screen.wolfwalkers.chess.resigned", sideName(game.whiteWon()));
                case STALEMATE -> Component.translatable("screen.wolfwalkers.chess.stalemate");
                default -> Component.translatable("screen.wolfwalkers.chess.draw_result");
            };
        } else if (game.inCheck()) {
            color = 0xFFFF7070;
            status = Component.translatable("screen.wolfwalkers.chess.check", sideName(game.whiteToMove()));
        } else {
            status = Component.translatable("screen.wolfwalkers.chess.turn", sideName(game.whiteToMove()));
        }
        g.drawString(font, font.split(status, PANEL_W).get(0), x, boardY + 26, color, true);
        if (font.split(status, PANEL_W).size() > 1) g.drawString(font, font.split(status, PANEL_W).get(1), x, boardY + 36, color, true);
        g.drawString(font, Component.translatable("screen.wolfwalkers.chess.moves", (game.history().size() + 1) / 2), x, boardY + 50, 0xFFB8B8B8, false);
    }

    private void drawPiece(GuiGraphics g, int piece, int x, int y, int size) {
        int type = Math.abs(piece) - 1;
        // atlas: fila 0 Wolfwalkers claros, 1 Wolfwalkers oscuros, 2 aldeanos claros, 3 aldeanos oscuros
        boolean white = piece > 0;
        boolean wolf = white == wolfWhite;
        int row = (wolf ? 0 : 2) + (white ? 0 : 1);
        g.blit(PIECES, x, y, size, size, type * 24, row * 24, 24, 24, 144, 96);
    }

    private Component pieceName(int piece) {
        String type = new String[]{"", "pawn", "knight", "bishop", "rook", "queen", "king"}[Math.abs(piece)];
        boolean wolf = (piece > 0) == wolfWhite;
        return Component.translatable("piece.wolfwalkers.chess." + (wolf ? "wolf." : "villager.") + type);
    }

    private Component sideName(boolean white) {
        boolean wolf = white == wolfWhite;
        return Component.translatable("screen.wolfwalkers.chess.side." + (white ? "white" : "black"),
                Component.translatable("screen.wolfwalkers.chess.faction." + (wolf ? "wolf" : "villager")));
    }
}
