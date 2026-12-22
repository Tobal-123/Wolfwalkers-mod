package com.example.wolfwalkers.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Las estatuillas 3D del ajedrez. Cada pieza es su sprite de 24x24 (el arte de las dos culturas) convertido en vóxeles:
 * cada píxel visible pasa a ser un cubito, con un grosor de {@value #DEPTH} capas, y solo se generan las caras que se ven
 * (las que no tocan a otro cubito). Así la misma figura sirve para la interfaz y para el tablero colocado en el mundo,
 * y conserva exactamente los colores del arte: cada cara toma el color de su píxel en el atlas.
 *
 * Unidades: 1.0 = el ancho del sprite (una casilla). x centrada, y desde la base, z centrada (el frente mira a +z).
 */
public final class PieceMeshes {
    public static final ResourceLocation ATLAS = new ResourceLocation("wolfwalkers", "textures/gui/chess_pieces.png");
    public static final int CELL = 24, COLS = 6, ROWS = 4, ATLAS_W = CELL * COLS, ATLAS_H = CELL * ROWS, DEPTH = 4;

    /** Códigos de normal: 0 +x, 1 -x, 2 +y, 3 -y, 4 +z (frente), 5 -z (espalda). */
    public static final float[][] NORMALS = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    public static final class Mesh {
        /** 12 floats por cara (4 vértices xyz). */
        public final float[] pos;
        /** 2 floats por cara: el centro del píxel de color, ya normalizado a 0..1 del atlas. */
        public final float[] uv;
        public final byte[] normal;
        public final int quads;

        Mesh(float[] pos, float[] uv, byte[] normal, int quads) {
            this.pos = pos;
            this.uv = uv;
            this.normal = normal;
            this.quads = quads;
        }
    }

    private static NativeImage image;
    private static final Mesh[] CACHE = new Mesh[COLS * ROWS];

    private PieceMeshes() { }

    /** Fila del atlas: 0 Wolfwalkers claros, 1 Wolfwalkers oscuros, 2 aldeanos claros, 3 aldeanos oscuros. */
    public static int row(boolean white, boolean wolf) {
        return (wolf ? 0 : 2) + (white ? 0 : 1);
    }

    /** @param type 1 peón .. 6 rey */
    public static Mesh get(int type, int row) {
        int index = row * COLS + (type - 1);
        Mesh m = CACHE[index];
        if (m == null) {
            m = build(type - 1, row);
            CACHE[index] = m;
        }
        return m;
    }

    /** Hay que llamarlo si se recargan los recursos (F3+T): vuelve a leer el arte. */
    public static void invalidate() {
        java.util.Arrays.fill(CACHE, null);
        if (image != null) {
            image.close();
            image = null;
        }
    }

    private static NativeImage atlas() {
        if (image == null) {
            try (InputStream in = Minecraft.getInstance().getResourceManager().getResourceOrThrow(ATLAS).open()) {
                image = NativeImage.read(in);
            } catch (Exception e) {
                throw new IllegalStateException("No se pudo leer el atlas de piezas de ajedrez", e);
            }
        }
        return image;
    }

    private static Mesh build(int col, int row) {
        NativeImage img = atlas();
        int ox = col * CELL, oy = row * CELL;
        boolean[][] solid = new boolean[CELL][CELL];
        for (int y = 0; y < CELL; y++) {
            for (int x = 0; x < CELL; x++) {
                solid[x][y] = ((img.getPixelRGBA(ox + x, oy + y) >>> 24) & 0xFF) > 16;
            }
        }
        List<float[]> quads = new ArrayList<>();      // {x0,y0,z0, x1,y1,z1, x2,y2,z2, x3,y3,z3, u, v, normal}
        final float s = 1.0F / CELL;
        for (int py = 0; py < CELL; py++) {
            for (int px = 0; px < CELL; px++) {
                if (!solid[px][py]) continue;
                float u = (ox + px + 0.5F) / ATLAS_W, v = (oy + py + 0.5F) / ATLAS_H;
                float x0 = (px - CELL / 2) * s, x1 = x0 + s;
                float y1 = (CELL - py) * s, y0 = y1 - s;                  // py=0 es la fila de arriba
                for (int k = 0; k < DEPTH; k++) {
                    float z0 = (k - DEPTH / 2.0F) * s, z1 = z0 + s;
                    // solo las caras que no tocan a otro cubito: las de delante/detrás solo en las capas de los extremos
                    if (k == DEPTH - 1) quads.add(face(4, x0, y0, z0, x1, y1, z1, u, v));
                    if (k == 0) quads.add(face(5, x0, y0, z0, x1, y1, z1, u, v));
                    if (px == CELL - 1 || !solid[px + 1][py]) quads.add(face(0, x0, y0, z0, x1, y1, z1, u, v));
                    if (px == 0 || !solid[px - 1][py]) quads.add(face(1, x0, y0, z0, x1, y1, z1, u, v));
                    if (py == 0 || !solid[px][py - 1]) quads.add(face(2, x0, y0, z0, x1, y1, z1, u, v));
                    if (py == CELL - 1 || !solid[px][py + 1]) quads.add(face(3, x0, y0, z0, x1, y1, z1, u, v));
                }
            }
        }
        float[] pos = new float[quads.size() * 12];
        float[] uv = new float[quads.size() * 2];
        byte[] normal = new byte[quads.size()];
        for (int i = 0; i < quads.size(); i++) {
            float[] q = quads.get(i);
            System.arraycopy(q, 0, pos, i * 12, 12);
            uv[i * 2] = q[12];
            uv[i * 2 + 1] = q[13];
            normal[i] = (byte) q[14];
        }
        return new Mesh(pos, uv, normal, quads.size());
    }

    /** La cara {@code n} del cubito con esquinas (x0,y0,z0)-(x1,y1,z1): 4 vértices, y el color (u, v) y la normal. */
    private static float[] face(int n, float x0, float y0, float z0, float x1, float y1, float z1, float u, float v) {
        float[][] c = switch (n) {
            case 0 -> new float[][]{{x1, y0, z0}, {x1, y1, z0}, {x1, y1, z1}, {x1, y0, z1}};
            case 1 -> new float[][]{{x0, y0, z1}, {x0, y1, z1}, {x0, y1, z0}, {x0, y0, z0}};
            case 2 -> new float[][]{{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}};
            case 3 -> new float[][]{{x0, y0, z1}, {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}};
            case 4 -> new float[][]{{x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}};
            default -> new float[][]{{x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}, {x1, y1, z0}};
        };
        float[] q = new float[15];
        for (int i = 0; i < 4; i++) {
            q[i * 3] = c[i][0];
            q[i * 3 + 1] = c[i][1];
            q[i * 3 + 2] = c[i][2];
        }
        q[12] = u;
        q[13] = v;
        q[14] = n;
        return q;
    }
}
