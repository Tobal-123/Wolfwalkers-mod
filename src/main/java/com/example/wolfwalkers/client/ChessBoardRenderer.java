package com.example.wolfwalkers.client;

import com.example.wolfwalkers.chess.ChessBoardBlock;
import com.example.wolfwalkers.chess.ChessBoardBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Las figuras en 3D sobre el tablero colocado en el mundo: las mismas estatuillas de la interfaz ({@link PieceMeshes}),
 * a la posición actual de la partida, mirando hacia el lado de las blancas (el que da al jugador al colocarlo).
 * Solo se dibujan de cerca, porque son muchas caras.
 */
public class ChessBoardRenderer implements BlockEntityRenderer<ChessBoardBlockEntity> {
    private static final float BOARD_TOP = 3.0F / 16.0F;      // el tablero mide 3 píxeles de alto
    private static final float SQUARE = 2.0F / 16.0F;         // y cada casilla, 2 píxeles de ancho
    private static final float SCALE = SQUARE * 0.95F;

    public ChessBoardRenderer(BlockEntityRendererProvider.Context context) { }

    @Override
    public int getViewDistance() {
        return 14;
    }

    @Override
    public void render(ChessBoardBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        int[] board = be.game().position().board;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(PieceMeshes.ATLAS));
        Direction facing = be.getBlockState().getValue(ChessBoardBlock.FACING);
        // el modelo del bloque se gira en el sentido de las agujas del reloj: norte 0, este 90, sur 180, oeste 270
        float turn = switch (facing) {
            case EAST -> 90.0F;
            case SOUTH -> 180.0F;
            case WEST -> 270.0F;
            default -> 0.0F;
        };
        pose.pushPose();
        pose.translate(0.5D, BOARD_TOP, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(-turn));
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        boolean wolfWhite = be.wolfWhite();
        for (int sq = 0; sq < 64; sq++) {
            int piece = board[sq];
            if (piece == 0) continue;
            boolean white = piece > 0;
            PieceMeshes.Mesh mesh = PieceMeshes.get(Math.abs(piece), PieceMeshes.row(white, white == wolfWhite));
            float ox = ((sq & 7) - 3.5F) * SQUARE, oz = (3.5F - (sq >> 3)) * SQUARE;
            for (int i = 0; i < mesh.quads; i++) {
                float[] nv = PieceMeshes.NORMALS[mesh.normal[i]];
                float u = mesh.uv[i * 2], v = mesh.uv[i * 2 + 1];
                for (int k = 0; k < 4; k++) {
                    vc.vertex(m, ox + mesh.pos[i * 12 + k * 3] * SCALE, mesh.pos[i * 12 + k * 3 + 1] * SCALE, oz + mesh.pos[i * 12 + k * 3 + 2] * SCALE)
                            .color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                            .normal(n, nv[0], nv[1], nv[2]).endVertex();
                }
            }
        }
        pose.popPose();
    }
}
