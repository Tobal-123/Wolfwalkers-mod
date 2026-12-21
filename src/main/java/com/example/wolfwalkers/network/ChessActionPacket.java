package com.example.wolfwalkers.network;

import com.example.wolfwalkers.chess.ChessBoardBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: una acción sobre un tablero. El servidor valida distancia y legalidad; el cliente solo pide. */
public class ChessActionPacket {
    public static final int MOVE = 0, RESET = 1, RESIGN = 2, DRAW = 3, MODE = 4, LEVEL = 5, SWAP = 6, RELEASE = 7, CULTURES = 8, END = 9;
    private final BlockPos pos;
    private final int action, a, b, c;

    public ChessActionPacket(BlockPos pos, int action, int a, int b, int c) {
        this.pos = pos;
        this.action = action;
        this.a = a;
        this.b = b;
        this.c = c;
    }

    public static ChessActionPacket move(BlockPos pos, int from, int to, int promo) {
        return new ChessActionPacket(pos, MOVE, from, to, promo);
    }

    public static ChessActionPacket simple(BlockPos pos, int action, int value) {
        return new ChessActionPacket(pos, action, value, 0, 0);
    }

    public static void encode(ChessActionPacket m, FriendlyByteBuf buf) {
        buf.writeBlockPos(m.pos);
        buf.writeByte(m.action);
        buf.writeByte(m.a);
        buf.writeByte(m.b);
        buf.writeByte(m.c);
    }

    public static ChessActionPacket decode(FriendlyByteBuf buf) {
        return new ChessActionPacket(buf.readBlockPos(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte());
    }

    public static void handle(ChessActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || player.distanceToSqr(msg.pos.getX() + 0.5D, msg.pos.getY() + 0.5D, msg.pos.getZ() + 0.5D) > 64.0D) return;
            if (!player.level().hasChunkAt(msg.pos)
                    || !(player.level().getBlockEntity(msg.pos) instanceof ChessBoardBlockEntity be)) return;
            switch (msg.action) {
                case MOVE -> {
                    if (msg.a < 0 || msg.a > 63 || msg.b < 0 || msg.b > 63) return;
                    if (!be.tryMove(player, msg.a, msg.b, msg.c)) {
                        // movimiento rechazado: se reenvía el estado real para que la pantalla se corrija sola
                        ModNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player),
                                com.example.wolfwalkers.network.ChessStatePacket.of(be, false));
                    }
                }
                case RESET -> be.reset();
                case RESIGN -> be.resign(player);
                case DRAW -> be.offerDraw();
                case MODE -> be.setMode(msg.a);
                case LEVEL -> be.setLevel(msg.a);
                case SWAP -> be.swapSides();
                case RELEASE -> be.releaseSeats(player);
                case CULTURES -> be.swapCultures();
                case END -> be.endChallenge();
                default -> { }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
