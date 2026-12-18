package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * While the local player sleeps, the camera switches to third person (from behind) so the player and the bed can be
 * seen; when they wake up, the camera they had before comes back. Client only: it changes nothing in the world.
 * The view is switched once when falling asleep, so the player can still change it with F5 while in bed.
 * The chat messages are also hidden while in bed (the history is kept and shows again on waking up).
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID, value = Dist.CLIENT)
public final class SleepCamera {
    /** The camera the player was using before going to bed, or null if they are not sleeping. */
    private static CameraType before;

    private SleepCamera() { }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {                 // left the world while in bed: forget it
            before = null;
            return;
        }
        if (mc.player.isSleeping()) {
            if (before == null) {                // just fell asleep
                before = mc.options.getCameraType();
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
        } else if (before != null) {             // just woke up
            mc.options.setCameraType(before);
            before = null;
        }
    }

    /** Hides the chat panel while the local player sleeps. The "Leave bed" button is not part of it, so it stays. */
    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Pre event) {
        if (event.getOverlay() != VanillaGuiOverlay.CHAT_PANEL.type()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.isSleeping()) event.setCanceled(true);
    }
}
