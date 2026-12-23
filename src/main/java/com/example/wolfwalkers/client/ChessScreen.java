package com.example.wolfwalkers.client;

import com.example.wolfwalkers.chess.ChessGame;
import com.example.wolfwalkers.chess.ChessMove;
import com.example.wolfwalkers.chess.Position;
import com.example.wolfwalkers.network.ChessActionPacket;
import com.example.wolfwalkers.network.ChessStatePacket;
import com.example.wolfwalkers.network.ModNetwork;
import com.example.wolfwalkers.registry.ModSounds;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

import java.util.Arrays;
import java.util.List;

/**
 * La interfaz del tablero, en 3D: una cámara en perspectiva sobre el tablero con sus figuras (los sprites de las dos
 * culturas convertidos en estatuillas de vóxeles, ver {@link PieceMeshes}). Se gira con el botón derecho, se acerca con la
 * rueda y {@code R} devuelve la vista. Solo dibuja y envía clics: la partida real está en el servidor
 * (ChessBoardBlockEntity); la pantalla reconstruye la misma partida con el motor para poder resaltar los movimientos
 * legales sin preguntar. Cerrar (Esc o «Cerrar») no pierde la partida, que sigue guardada en el bloque.
 *
 * La proyección se calcula a mano (la interfaz de Minecraft es ortogonal): cada cara se proyecta, se descartan las que miran
 * hacia atrás y el resto se dibuja de lejos a cerca.
 */
public class ChessScreen extends Screen {
    private static final ResourceLocation PIECES = PieceMeshes.ATLAS;
    private static final int LIGHT = 0xFFE8D3A8, DARK = 0xFF9C7248;
    private static final long ANIM_MS = 320L;
    private static final int PANEL_W = 132, BTN_H = 16, GAP = 2;
    private static final double CAM_DIST = 12.0D, PIECE_SCALE = 0.95D, BOARD_HALF = 4.0D, FRAME = 0.45D, FRAME_DEPTH = 0.5D;
    private static final float[] SHADE = {0.78F, 0.78F, 1.0F, 0.55F, 0.95F, 0.70F};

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

    // cámara
    private double userYaw, pitch = Math.toRadians(54.0D), zoom = 1.0D;
    private boolean dragging;

    // marco de la vista (calculado en init)
    private int vw, cx, cy;
    private double focal;
    private double sinY, cosY, sinP, cosP;

    // caras de las figuras de este cuadro
    private float[] qx = new float[8192], qy = new float[8192], qu = new float[1024], qv = new float[1024], qshade = new float[1024];
    private long[] keys = new long[1024];
    private int faces;
    // figuras de este cuadro (para elegirlas con el ratón)
    private final int[] pieceSq = new int[64];
    private final float[][] pieceRect = new float[64][4];
    private final float[] pieceDepth = new float[64];
    private int pieceCount;

    private int hoverSq = -1;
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
        // una jugada nueva sobre la misma partida: se anima (la figura se levanta y se desliza); cualquier otro cambio, de golpe
        if (after.size() == before.size() + 1 && after.subList(0, before.size()).equals(before)) {
            animMove = after.get(after.size() - 1);
            animPiece = old.position().board[animMove.from()];
            animStart = Util.getMillis();
            playMoveSounds(old.position().isCapture(animMove));
        } else {
            animMove = null;
        }
        clearSelection();
        refreshButtons();
    }

    /**
     * Los sonidos del ajedrez solo existen aquí: los oye quien tiene el tablero abierto, nunca quien pasa al lado.
     * Jaque: aullido si lo dan los Wolfwalkers, cuerno si lo dan los aldeanos.
     */
    private void playMoveSounds(boolean capture) {
        var sounds = Minecraft.getInstance().getSoundManager();
        sounds.play(SimpleSoundInstance.forUI((capture ? ModSounds.CHESS_CAPTURE : ModSounds.CHESS_MOVE).get(), 1.0F, 1.0F));
        if (!game.inCheck()) return;
        boolean wolves = !game.whiteToMove() == wolfWhite;
        sounds.play(SimpleSoundInstance.forUI((wolves ? ModSounds.CHESS_CHECK_WOLF : ModSounds.CHESS_CHECK_VILLAGER).get(), 1.0F, 0.7F));
    }

    // ------------------------------------------------------------------ layout
    @Override
    protected void init() {
        vw = this.width - PANEL_W - 24;
        cx = vw / 2;
        cy = this.height / 2 + 4;
        int x = this.width - PANEL_W - 8;
        int y = 62;
        bReset = addRenderableWidget(button(x, y, b -> send(ChessActionPacket.simple(pos, ChessActionPacket.RESET, 0)))); y += BTN_H + GAP;
        bResign = addRenderableWidget(button(x, y, b -> send(ChessActionPacket.simple(pos, ChessActionPacket.RESIGN, 0)))); y += BTN_H + GAP;
        bDraw = addRenderableWidget(button(x, y, b -> send(ChessActionPacket.simple(pos, ChessActionPacket.DRAW, 0)))); y += BTN_H + GAP;
        bMode = addRenderableWidget(button(x, y, b -> send(locked ? ChessActionPacket.simple(pos, ChessActionPacket.END, 0)
                : ChessActionPacket.simple(pos, ChessActionPacket.MODE, mode + 1)))); y += BTN_H + GAP;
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
        bLevel.setMessage(Component.translatable("screen.wolfwalkers.chess.level." + aiLevel));
        bLevel.active = !locked;
        bSwap.setMessage(Component.translatable("screen.wolfwalkers.chess.swap"));
        bRelease.setMessage(Component.translatable("screen.wolfwalkers.chess.release"));
        bCultures.setMessage(Component.translatable("screen.wolfwalkers.chess.cultures"));
        bCultures.visible = !locked;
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

    // ------------------------------------------------------------------ cámara
    private boolean flipped() {
        return mode == 1 && !humanWhite;
    }

    private double yaw() {
        return userYaw + (flipped() ? Math.PI : 0.0D);
    }

    private void setupCamera() {
        double yaw = yaw();
        sinY = Math.sin(yaw);
        cosY = Math.cos(yaw);
        sinP = Math.sin(pitch);
        cosP = Math.cos(pitch);
        focal = zoom * 0.66D * Math.min(vw, this.height * 1.25D) * CAM_DIST / 9.0D;
    }

    /** Del tablero (X a la derecha, Z hacia las blancas) al marco girado de la cámara. */
    private double rotX(double x, double z) { return x * cosY + z * sinY; }
    private double rotZ(double x, double z) { return -x * sinY + z * cosY; }

    private final float[] out = new float[3];

    /** Proyecta un punto del marco girado; en {@code out}: pantalla x, y y profundidad. Falso si queda tras la cámara. */
    private boolean project(double rx, double ry, double rz) {
        double dy = ry - CAM_DIST * sinP, dz = rz - CAM_DIST * cosP;
        double zc = -sinP * dy - cosP * dz;
        if (zc < 0.5D) return false;
        double yc = cosP * dy - sinP * dz;
        out[0] = (float) (cx + focal * rx / zc);
        out[1] = (float) (cy - focal * yc / zc);
        out[2] = (float) zc;
        return true;
    }

    private boolean projectBoard(double x, double y, double z) {
        return project(rotX(x, z), y, rotZ(x, z));
    }

    /** Casilla bajo el rayo del ratón (sobre el plano del tablero), o -1. */
    private int planePick(double mx, double my) {
        double vx = (mx - cx) / focal, vy = -(my - cy) / focal;
        // dirección en el marco girado: x*derecha + y*arriba + 1*adelante, con derecha=(1,0,0), arriba=(0,cosP,-sinP), adelante=(0,-sinP,-cosP)
        double dx = vx;
        double dyy = vy * cosP - sinP;
        double dz = -vy * sinP - cosP;
        if (Math.abs(dyy) < 1.0E-6D) return -1;
        double t = -(CAM_DIST * sinP) / dyy;
        if (t <= 0) return -1;
        double hx = dx * t, hz = CAM_DIST * cosP + dz * t;
        // deshacer el giro
        double bx = hx * cosY - hz * sinY, bz = hx * sinY + hz * cosY;
        int file = (int) Math.floor(bx + BOARD_HALF), rank = (int) Math.floor(BOARD_HALF - bz);
        return file < 0 || file > 7 || rank < 0 || rank > 7 ? -1 : rank * 8 + file;
    }

    private int pick(double mx, double my) {
        int best = -1;
        float bestDepth = Float.MAX_VALUE;
        for (int i = 0; i < pieceCount; i++) {
            float[] r = pieceRect[i];
            if (mx >= r[0] && mx <= r[2] && my >= r[1] && my <= r[3] && pieceDepth[i] < bestDepth) {
                bestDepth = pieceDepth[i];
                best = pieceSq[i];
            }
        }
        return best >= 0 ? best : planePick(mx, my);
    }

    // ------------------------------------------------------------------- ratón
    private boolean inView(double mx) {
        return mx < vw + 8;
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
        if (button == 1 && inView(mx)) {
            dragging = true;
            return true;
        }
        if (button != 0 || !inView(mx)) return false;
        if (promoFrom >= 0) return clickPromotion(mx, my);
        int sq = pick(mx, my);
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

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (button == 1) dragging = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (button == 1 && dragging) {
            userYaw += dx * 0.012D;
            pitch = Math.max(Math.toRadians(22.0D), Math.min(Math.toRadians(80.0D), pitch + dy * 0.008D));
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (!inView(mx)) return super.mouseScrolled(mx, my, delta);
        zoom = Math.max(0.55D, Math.min(1.9D, zoom * (1.0D + delta * 0.1D)));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_R) {            // R: volver a la vista inicial
            userYaw = 0.0D;
            pitch = Math.toRadians(54.0D);
            zoom = 1.0D;
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    private static final int[] PROMOS = {Position.QUEEN, Position.ROOK, Position.BISHOP, Position.KNIGHT};
    private static final int PROMO_CELL = 34;

    private boolean clickPromotion(double mx, double my) {
        int x0 = cx - PROMO_CELL * 2, y0 = cy - PROMO_CELL / 2;
        for (int i = 0; i < 4; i++) {
            int x = x0 + i * PROMO_CELL;
            if (mx >= x && mx < x + PROMO_CELL && my >= y0 && my < y0 + PROMO_CELL) {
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
        g.flush();
        setupCamera();
        Matrix4f matrix = g.pose().last().pose();

        List<ChessMove> hist = game.history();
        ChessMove last = hist.isEmpty() ? null : hist.get(hist.size() - 1);
        int kingInCheck = game.inCheck() ? game.position().kingSquare(game.whiteToMove()) : -1;
        long now = Util.getMillis();
        boolean animating = animMove != null && now - animStart < ANIM_MS;
        if (!animating) animMove = null;

        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // 1) el marco con su grosor y las casillas (todo plano, de modo que va por debajo de las figuras)
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        drawFrame(bb, matrix);
        for (int sq = 0; sq < 64; sq++) {
            boolean light = ((sq >> 3) + (sq & 7)) % 2 == 1;
            squareQuad(bb, matrix, sq, 0.0D, 0.0D, light ? LIGHT : DARK);
            int tint = 0;
            if (last != null && (sq == last.from() || sq == last.to())) tint = 0x66E8D630;
            if (sq == kingInCheck) tint = 0xAAD03030;
            if (sq == selected) tint = 0x9950C850;
            if (tint != 0) squareQuad(bb, matrix, sq, 0.0D, 0.004D, tint);
        }
        for (ChessMove m : targets) {
            boolean capture = game.position().isCapture(m);
            squareQuad(bb, matrix, m.to(), capture ? 0.05D : 0.32D, 0.006D, capture ? 0xAAD03030 : 0xBB2E7D32);
        }
        if (hoverSq >= 0 && promoFrom < 0) squareQuad(bb, matrix, hoverSq, 0.0D, 0.008D, 0x33FFFFFF);
        BufferUploader.drawWithShader(bb.end());

        // coordenadas en el borde del tablero
        for (int i = 0; i < 8; i++) {
            if (projectBoard(i - 3.5D, 0.0D, BOARD_HALF + 0.24D))
                g.drawCenteredString(font, String.valueOf((char) ('a' + i)), (int) out[0], (int) out[1] - 4, 0xFFE8D3A8);
            if (projectBoard(-BOARD_HALF - 0.24D, 0.0D, 3.5D - i))
                g.drawCenteredString(font, String.valueOf(i + 1), (int) out[0], (int) out[1] - 4, 0xFFE8D3A8);
        }
        g.flush();

        // 2) las figuras: se reúnen todas sus caras visibles, se ordenan de lejos a cerca y se dibujan con el atlas
        gatherPieces(animating, now);
        hoverSq = promoFrom >= 0 ? -1 : (inView(mx) ? pick(mx, my) : -1);
        drawFaces(matrix);

        RenderSystem.enableDepthTest();
        drawPanel(g);
        if (promoFrom >= 0) drawPromotion(g);
        super.render(g, mx, my, partial);

        if (hoverSq >= 0 && game.position().board[hoverSq] != 0 && promoFrom < 0 && !(mx > vw + 8)) {
            g.renderTooltip(font, pieceName(game.position().board[hoverSq]), mx, my);
        }
    }

    private void drawFrame(BufferBuilder bb, Matrix4f matrix) {
        double o = BOARD_HALF + FRAME;
        // paredes del grosor del tablero: solo las que miran a la cámara
        double[][] sides = {{-o, -o, o, -o, 0, -1}, {o, -o, o, o, 1, 0}, {o, o, -o, o, 0, 1}, {-o, o, -o, -o, -1, 0}};
        for (double[] s : sides) {
            double nx = rotX(s[4], s[5]), nz = rotZ(s[4], s[5]);
            double mxp = rotX((s[0] + s[2]) / 2, (s[1] + s[3]) / 2), mzp = rotZ((s[0] + s[2]) / 2, (s[1] + s[3]) / 2);
            double toCamY = CAM_DIST * sinP, toCamZ = CAM_DIST * cosP - mzp;
            if (nx * (0 - mxp) + 0 * toCamY + nz * toCamZ <= 0) continue;
            if (!projectBoard(s[0], 0.0D, s[1])) continue;
            float ax = out[0], ay = out[1];
            if (!projectBoard(s[2], 0.0D, s[3])) continue;
            float bx = out[0], by = out[1];
            if (!projectBoard(s[2], -FRAME_DEPTH, s[3])) continue;
            float cx2 = out[0], cy2 = out[1];
            if (!projectBoard(s[0], -FRAME_DEPTH, s[1])) continue;
            float dx2 = out[0], dy2 = out[1];
            int shade = s[5] != 0 ? 0xFF5A3A1E : 0xFF4A2F18;
            vertex(bb, matrix, ax, ay, shade); vertex(bb, matrix, bx, by, shade);
            vertex(bb, matrix, cx2, cy2, shade); vertex(bb, matrix, dx2, dy2, shade);
        }
        // la cara de arriba del marco (la madera alrededor de las casillas)
        if (projectBoard(-o, 0.0D, -o)) { float[] a = {out[0], out[1]};
            if (projectBoard(o, 0.0D, -o)) { float[] b = {out[0], out[1]};
                if (projectBoard(o, 0.0D, o)) { float[] c = {out[0], out[1]};
                    if (projectBoard(-o, 0.0D, o)) {
                        int wood = 0xFF3B2A1A;
                        vertex(bb, matrix, a[0], a[1], wood); vertex(bb, matrix, b[0], b[1], wood);
                        vertex(bb, matrix, c[0], c[1], wood); vertex(bb, matrix, out[0], out[1], wood);
                    } } } }
    }

    private void squareQuad(BufferBuilder bb, Matrix4f matrix, int sq, double inset, double lift, int argb) {
        double x0 = (sq & 7) - BOARD_HALF + inset, x1 = (sq & 7) + 1 - BOARD_HALF - inset;
        double z1 = BOARD_HALF - (sq >> 3) - inset, z0 = BOARD_HALF - (sq >> 3) - 1 + inset;
        if (!projectBoard(x0, lift, z0)) return;
        float ax = out[0], ay = out[1];
        if (!projectBoard(x1, lift, z0)) return;
        float bx = out[0], by = out[1];
        if (!projectBoard(x1, lift, z1)) return;
        float cx2 = out[0], cy2 = out[1];
        if (!projectBoard(x0, lift, z1)) return;
        vertex(bb, matrix, ax, ay, argb); vertex(bb, matrix, bx, by, argb);
        vertex(bb, matrix, cx2, cy2, argb); vertex(bb, matrix, out[0], out[1], argb);
    }

    private static void vertex(BufferBuilder bb, Matrix4f m, float x, float y, int argb) {
        bb.vertex(m, x, y, 0.0F).color((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, (argb >>> 24) & 255).endVertex();
    }

    // ----------------------------------------------------------------- figuras
    private void gatherPieces(boolean animating, long now) {
        faces = 0;
        pieceCount = 0;
        for (int sq = 0; sq < 64; sq++) {
            int piece = game.position().board[sq];
            if (piece == 0 || (animating && sq == animMove.to())) continue;
            addPiece(piece, sq, (sq & 7) - 3.5D, 0.0D, 3.5D - (sq >> 3));
        }
        if (animating) {
            float t = (now - animStart) / (float) ANIM_MS;
            t = t * t * (3 - 2 * t);
            double fx = (animMove.from() & 7) - 3.5D, fz = 3.5D - (animMove.from() >> 3);
            double tx = (animMove.to() & 7) - 3.5D, tz = 3.5D - (animMove.to() >> 3);
            addPiece(animPiece, animMove.to(), fx + (tx - fx) * t, Math.sin(t * Math.PI) * 0.9D, fz + (tz - fz) * t);
        }
        // de lejos a cerca: la mayor profundidad primero
        Arrays.sort(keys, 0, faces);
    }

    private void addPiece(int piece, int sq, double bx, double by, double bz) {
        boolean white = piece > 0;
        PieceMeshes.Mesh mesh = PieceMeshes.get(Math.abs(piece), PieceMeshes.row(white, white == wolfWhite));
        // la figura mira siempre a la cámara: su posición se gira con el tablero, pero ella no
        double rx = rotX(bx, bz), rz = rotZ(bx, bz), ry = by + 0.02D;
        double camY = CAM_DIST * sinP, camZ = CAM_DIST * cosP;
        ensure(faces + mesh.quads);
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        float rectDepth = 0;
        for (int i = 0; i < mesh.quads; i++) {
            float[] n = PieceMeshes.NORMALS[mesh.normal[i]];
            double cxm = 0, cym = 0, czm = 0;
            for (int k = 0; k < 4; k++) {
                cxm += mesh.pos[i * 12 + k * 3];
                cym += mesh.pos[i * 12 + k * 3 + 1];
                czm += mesh.pos[i * 12 + k * 3 + 2];
            }
            double fcx = rx + cxm / 4 * PIECE_SCALE, fcy = ry + cym / 4 * PIECE_SCALE, fcz = rz + czm / 4 * PIECE_SCALE;
            // cara de espaldas a la cámara: no se dibuja
            if (n[0] * (0 - fcx) + n[1] * (camY - fcy) + n[2] * (camZ - fcz) <= 0) continue;
            int f = faces;
            float depth = 0;
            boolean ok = true;
            for (int k = 0; k < 4; k++) {
                double vx = rx + mesh.pos[i * 12 + k * 3] * PIECE_SCALE;
                double vy = ry + mesh.pos[i * 12 + k * 3 + 1] * PIECE_SCALE;
                double vz = rz + mesh.pos[i * 12 + k * 3 + 2] * PIECE_SCALE;
                if (!project(vx, vy, vz)) { ok = false; break; }
                qx[f * 8 + k * 2] = out[0];
                qy[f * 8 + k * 2] = out[1];
                depth += out[2];
            }
            if (!ok) continue;
            qu[f] = mesh.uv[i * 2];
            qv[f] = mesh.uv[i * 2 + 1];
            qshade[f] = SHADE[mesh.normal[i]];
            keys[f] = ((long) (Integer.MAX_VALUE - Float.floatToIntBits(depth / 4)) << 32) | f;
            if (mesh.normal[i] == 4) {                              // el frente da el rectángulo para elegir la figura con el ratón
                for (int k = 0; k < 4; k++) {
                    minX = Math.min(minX, qx[f * 8 + k * 2]); maxX = Math.max(maxX, qx[f * 8 + k * 2]);
                    minY = Math.min(minY, qy[f * 8 + k * 2]); maxY = Math.max(maxY, qy[f * 8 + k * 2]);
                }
                rectDepth = depth / 4;
            }
            faces++;
        }
        if (maxX > minX && pieceCount < 64) {
            float w = maxX - minX, h = maxY - minY;                   // se recorta: los sprites no llenan su cuadro
            pieceRect[pieceCount] = new float[]{minX + w * 0.18F, minY + h * 0.05F, maxX - w * 0.18F, maxY};
            pieceSq[pieceCount] = sq;
            pieceDepth[pieceCount] = rectDepth;
            pieceCount++;
        }
    }

    private void ensure(int n) {
        if (n > qu.length) {
            int cap = Math.max(n, qu.length * 2);
            qx = Arrays.copyOf(qx, cap * 8);
            qy = Arrays.copyOf(qy, cap * 8);
            qu = Arrays.copyOf(qu, cap);
            qv = Arrays.copyOf(qv, cap);
            qshade = Arrays.copyOf(qshade, cap);
            keys = Arrays.copyOf(keys, cap);
        }
    }

    private void drawFaces(Matrix4f matrix) {
        if (faces == 0) return;
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, PIECES);
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < faces; i++) {
            int f = (int) (keys[i] & 0xFFFFFFFFL);
            int shade = (int) (qshade[f] * 255.0F);
            for (int k = 0; k < 4; k++) {
                bb.vertex(matrix, qx[f * 8 + k * 2], qy[f * 8 + k * 2], 0.0F).uv(qu[f], qv[f]).color(shade, shade, shade, 255).endVertex();
            }
        }
        BufferUploader.drawWithShader(bb.end());
    }

    // ------------------------------------------------------------- superposición 2D
    private void drawPromotion(GuiGraphics g) {
        boolean white = game.whiteToMove();
        int x0 = cx - PROMO_CELL * 2, y0 = cy - PROMO_CELL / 2;
        g.fill(x0 - 4, y0 - 4, x0 + PROMO_CELL * 4 + 4, y0 + PROMO_CELL + 4, 0xEE20140A);
        for (int i = 0; i < 4; i++) {
            g.fill(x0 + i * PROMO_CELL, y0, x0 + (i + 1) * PROMO_CELL, y0 + PROMO_CELL, i % 2 == 0 ? LIGHT : DARK);
            drawPiece2D(g, white ? PROMOS[i] : -PROMOS[i], x0 + i * PROMO_CELL, y0, PROMO_CELL);
        }
        g.drawCenteredString(font, Component.translatable("screen.wolfwalkers.chess.promote"), cx, y0 - 16, 0xFFFFFFFF);
    }

    private void drawPiece2D(GuiGraphics g, int piece, int x, int y, int size) {
        boolean white = piece > 0;
        g.blit(PIECES, x, y, size, size, (Math.abs(piece) - 1) * 24, PieceMeshes.row(white, white == wolfWhite) * 24, 24, 24,
                PieceMeshes.ATLAS_W, PieceMeshes.ATLAS_H);
    }

    private void drawPanel(GuiGraphics g) {
        int x = this.width - PANEL_W - 8;
        g.drawString(font, this.title, x, 8, 0xFFFFE9B0, true);
        if (locked && !opponent.isEmpty()) {
            Component versus = Component.translatable("screen.wolfwalkers.chess.versus", opponent,
                    Component.translatable("screen.wolfwalkers.chess.skill." + aiLevel));
            g.drawString(font, font.split(versus, PANEL_W).get(0), x, 20, 0xFFB8E6B8, false);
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
        var lines = font.split(status, PANEL_W);
        for (int i = 0; i < Math.min(2, lines.size()); i++) g.drawString(font, lines.get(i), x, 32 + i * 10, color, true);
        g.drawString(font, Component.translatable("screen.wolfwalkers.chess.moves", (game.history().size() + 1) / 2), x, 52, 0xFFB8B8B8, false);
        g.drawString(font, Component.translatable("screen.wolfwalkers.chess.hint"), 8, this.height - 12, 0xFF9A9A9A, false);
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
