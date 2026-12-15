package com.example.wolfwalkers.network;

import com.example.wolfwalkers.client.FavorMarkerRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Server -> client: the villagers near the player that carry a marker over their head (see village/FavorMarkers): for
 * each one its entity id and the marker (1 = "?" has a favour to ask, 2 = "!" an errand can be handed in, 3 = envelope: a message to deliver here). It always holds the
 * whole current list, so a villager that is missing from it has no marker any more (an empty list clears them all).
 */
public class FavorMarkersPacket {
    public final int[] ids;
    public final byte[] marks;

    public FavorMarkersPacket(int[] ids, byte[] marks) {
        this.ids = ids;
        this.marks = marks;
    }

    public static FavorMarkersPacket of(Map<Integer, Integer> markers) {
        int[] ids = new int[markers.size()];
        byte[] marks = new byte[markers.size()];
        int i = 0;
        for (Map.Entry<Integer, Integer> entry : markers.entrySet()) {
            ids[i] = entry.getKey();
            marks[i++] = (byte) (int) entry.getValue();
        }
        return new FavorMarkersPacket(ids, marks);
    }

    public static void encode(FavorMarkersPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.ids.length);
        for (int i = 0; i < msg.ids.length; i++) {
            buf.writeVarInt(msg.ids[i]);
            buf.writeByte(msg.marks[i]);
        }
    }

    public static FavorMarkersPacket decode(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        int[] ids = new int[size];
        byte[] marks = new byte[size];
        for (int i = 0; i < size; i++) {
            ids[i] = buf.readVarInt();
            marks[i] = buf.readByte();
        }
        return new FavorMarkersPacket(ids, marks);
    }

    public static void handle(FavorMarkersPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            Map<Integer, Integer> map = new HashMap<>();
            for (int i = 0; i < msg.ids.length; i++) map.put(msg.ids[i], (int) msg.marks[i]);
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FavorMarkerRenderer.update(map));
        });
        ctx.get().setPacketHandled(true);
    }
}
