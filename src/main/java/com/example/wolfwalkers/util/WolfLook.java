package com.example.wolfwalkers.util;

import com.example.wolfwalkers.entity.WolfCoat;
import com.example.wolfwalkers.entity.WolfEyes;
import com.example.wolfwalkers.network.ModNetwork;
import com.example.wolfwalkers.network.SyncLookPacket;
import com.example.wolfwalkers.registry.ModEffects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.PacketDistributor;

/**
 * A player's wolf look (coat + eyes) is stored in the player's data on the server and encoded
 * in the amplifier of the Wolf Form effect (10 + coat*8 + eyes), which Minecraft already syncs to everyone.
 */
public final class WolfLook {
    public static final String COAT_KEY = "ww_coat";
    public static final String EYES_KEY = "ww_eyes";
    private static final int OFFSET = 10;

    private WolfLook() {}

    public static int coat(Player player) {
        return clampCoat(player.getPersistentData().getInt(COAT_KEY));
    }

    public static int eyes(Player player) {
        return clampEyes(player.getPersistentData().getInt(EYES_KEY));
    }

    public static int amplifier(Player player) {
        return OFFSET + coat(player) * 8 + eyes(player);
    }

    /** Reads the look from an entity that is currently in wolf form (works on the client too). */
    public static int coatOf(LivingEntity entity) {
        int a = amplifierOf(entity) - OFFSET;
        return a < 0 ? 0 : clampCoat((a >> 3) & 7);
    }

    public static int eyesOf(LivingEntity entity) {
        int a = amplifierOf(entity) - OFFSET;
        return a < 0 ? 0 : clampEyes(a & 7);
    }

    private static int amplifierOf(LivingEntity entity) {
        MobEffectInstance instance = entity.getEffect(ModEffects.WOLF_FORM.get());
        return instance == null ? 0 : instance.getAmplifier();
    }

    public static void set(ServerPlayer player, int coat, int eyes) {
        CompoundTag data = player.getPersistentData();
        data.putInt(COAT_KEY, clampCoat(coat));
        data.putInt(EYES_KEY, clampEyes(eyes));
        if (ModEffects.isWolf(player)) {
            WolfForm.withoutHumanGuard(() -> {
                player.removeEffect(ModEffects.WOLF_FORM.get());
                player.addEffect(new MobEffectInstance(ModEffects.WOLF_FORM.get(),
                        MobEffectInstance.INFINITE_DURATION, amplifier(player), false, false, true));
            });
        }
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new SyncLookPacket(coat(player), eyes(player)));
    }

    private static int clampCoat(int v) { return Math.max(0, Math.min(WolfCoat.CUSTOM_COUNT - 1, v)); }
    private static int clampEyes(int v) { return Math.max(0, Math.min(WolfEyes.COUNT - 1, v)); }
}
