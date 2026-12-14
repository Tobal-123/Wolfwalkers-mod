package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.village.VillageStanding;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The reputation side bar: a thin vertical bar on the right edge of the screen that shows what the village the player
 * is standing in thinks of them. The middle is neutral; GREEN grows upwards (good reputation: the villagers accept you)
 * and RED grows downwards (bad reputation: distrust and hostility). It slides smoothly when the value changes, glows when it is full
 * (at either end the village reacts, see village/ReputationEvents), and fades away when the player leaves the village.
 *
 * The server sends the number (see ReputationPacket); this class only draws it.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ReputationHud {
    private static final int BAR_W = 7;
    private static final int HALF = 48;                 // pixels from the middle to either end
    private static final int MARGIN = 6;
    private static final int GREEN = 0xFF4CC24F, GREEN_DARK = 0xFF2C7A30;
    private static final int RED = 0xFFD23B32, RED_DARK = 0xFF7E211C;

    private static boolean inVillage;
    private static int standing;
    private static float shown;          // the value being drawn: it chases `standing`
    private static float alpha;          // 0 hidden .. 1 fully visible
    private static long lastMs;

    private ReputationHud() { }

    /** Called when the server sends the current reputation. */
    public static void update(boolean in, int value) {
        if (in && !inVillage) shown = value;         // entering a village: no slide from the old number
        inVillage = in;
        standing = value;
    }

    @SubscribeEvent
    public static void onRegister(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("reputation", ReputationHud::render);
    }

    private static void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        long now = Util.getMillis();
        float dt = lastMs == 0L ? 0.0F : Math.min(0.25F, (now - lastMs) / 1000.0F);
        lastMs = now;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        alpha = Math.max(0.0F, Math.min(1.0F, alpha + (inVillage ? dt * 3.0F : -dt * 1.5F)));
        shown += (standing - shown) * Math.min(1.0F, dt * 6.0F);
        if (alpha <= 0.01F) return;

        int x = width - MARGIN - BAR_W;
        int mid = height / 2;
        int top = mid - HALF, bottom = mid + HALF;
        int a = (int) (alpha * 255.0F) << 24;

        // frame and background
        boolean full = Math.abs(standing) >= Math.abs(VillageStanding.HATED_AT);
        int glow = full ? (int) ((0.55F + 0.45F * Math.sin(now / 220.0D)) * alpha * 255.0F) << 24 : 0;
        int glowColor = standing > 0 ? 0x60E060 : 0xE05048;
        if (full) g.fill(x - 3, top - 3, x + BAR_W + 3, bottom + 3, glow | glowColor);
        g.fill(x - 1, top - 1, x + BAR_W + 1, bottom + 1, a | 0x000000);
        g.fill(x, top, x + BAR_W, bottom, a | 0x2A2A2A);

        // the half that is "good" (above) and the half that is "bad" (below), each a little darker than its fill
        g.fill(x, top, x + BAR_W, mid, withAlpha(GREEN_DARK, alpha * 0.55F));
        g.fill(x, mid, x + BAR_W, bottom, withAlpha(RED_DARK, alpha * 0.55F));

        // the fill
        int pixels = Math.round(Math.abs(shown) / 100.0F * HALF);
        if (shown > 0.4F) g.fill(x, mid - pixels, x + BAR_W, mid, withAlpha(GREEN, alpha));
        else if (shown < -0.4F) g.fill(x, mid, x + BAR_W, mid + pixels, withAlpha(RED, alpha));

        // ticks every quarter, and the neutral line
        for (int i = -3; i <= 3; i++) {
            if (i == 0) continue;
            int y = mid - i * HALF / 4;
            g.fill(x, y, x + 2, y + 1, a | 0x000000);
        }
        g.fill(x - 2, mid, x + BAR_W + 2, mid + 1, a | 0xFFFFFF);

        // a sign at each end and the word for the current tier, to the left of the bar
        if (alpha > 0.4F) {
            g.drawString(mc.font, "+", x + 1, top - 11, withAlpha(GREEN, alpha), false);
            g.drawString(mc.font, "-", x + 2, bottom + 3, withAlpha(RED, alpha), false);
            int tier = VillageStanding.tier(standing);
            Component label = Component.translatable("screen.wolfwalkers.talk.standing." + tier);
            int color = tier <= 1 ? withAlpha(0xFFE06666, alpha) : tier == 2 ? withAlpha(0xFFC8B89A, alpha) : withAlpha(0xFFE8C766, alpha);
            int labelWidth = mc.font.width(label);
            g.drawString(mc.font, label, x - labelWidth - 5, mid - 4, color, true);
        }
    }

    private static int withAlpha(int rgb, float alpha) {
        return ((int) (Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F) << 24) | (rgb & 0xFFFFFF);
    }
}
