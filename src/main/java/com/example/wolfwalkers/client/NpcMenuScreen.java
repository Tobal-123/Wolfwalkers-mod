package com.example.wolfwalkers.client;

import com.example.wolfwalkers.entity.WolfwalkerNpc;
import com.example.wolfwalkers.network.ModNetwork;
import com.example.wolfwalkers.network.NpcActionPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Small box shown when you right-click a wild villager: talk, trade, or leave. */
public class NpcMenuScreen extends Screen {
    private static final int W = 160;
    private static final int H = 112;

    private final WolfwalkerNpc npc;

    public NpcMenuScreen(WolfwalkerNpc npc) {
        super(npc.getDisplayName());
        this.npc = npc;
    }

    public static void open(WolfwalkerNpc npc) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null) mc.setScreen(new NpcMenuScreen(npc));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int top = this.height / 2 - H / 2;
        addRenderableWidget(Button.builder(Component.translatable("screen.wolfwalkers.npc.talk"), b -> choose(NpcActionPacket.TALK))
                .bounds(cx - 60, top + 40, 120, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.wolfwalkers.npc.trade"), b -> choose(NpcActionPacket.TRADE))
                .bounds(cx - 60, top + 64, 120, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.wolfwalkers.npc.leave"), b -> this.onClose())
                .bounds(cx - 60, top + 88, 120, 20).build());
    }

    private void choose(int action) {
        ModNetwork.CHANNEL.sendToServer(new NpcActionPacket(npc.getId(), action));
        this.onClose();
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (npc.isRemoved() || mc.player == null || mc.player.distanceToSqr(npc) > 64.0D) {
            this.onClose();
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        int cx = this.width / 2;
        int top = this.height / 2 - H / 2;
        g.fill(cx - W / 2 - 1, top - 1, cx + W / 2 + 1, top + H + 1, 0xFF000000);
        g.fill(cx - W / 2, top, cx + W / 2, top + H, 0xE0302418);
        g.drawCenteredString(this.font, this.title, cx, top + 8, 0xFFFFFF);
        g.drawCenteredString(this.font, Component.translatable("screen.wolfwalkers.npc.prompt"), cx, top + 24, 0xC8B89A);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
