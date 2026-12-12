package com.example.wolfwalkers.client;

import com.example.wolfwalkers.network.ModNetwork;
import com.example.wolfwalkers.network.WolfMenuDataPacket;
import com.example.wolfwalkers.network.WolfOrderPacket;
import com.example.wolfwalkers.pack.WolfOrder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Wolf;

/**
 * Menu of a tamed wolf (same look as the villager menu): name, health and needs, pack, and the orders.
 * It only shows what the server sends and sends orders back; the server does the actual work.
 */
public class WolfMenuScreen extends Screen {
    private static final int W = 190;
    private static final int H = 246;

    private final int entityId;
    private WolfMenuDataPacket data;
    private int refreshIn = 20;
    private Button breedButton, noBreedButton;
    private final Button[] orderButtons = new Button[WolfOrder.values().length];

    private WolfMenuScreen(Wolf wolf, WolfMenuDataPacket data) {
        super(wolf.getDisplayName());
        this.entityId = wolf.getId();
        this.data = data;
    }

    /** Called for every data packet: opens the menu, or refreshes it if it is already open for this wolf. */
    public static void receive(WolfMenuDataPacket data) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (mc.screen instanceof WolfMenuScreen open && open.entityId == data.entityId) {
            open.data = data;
            open.updateButtons();
            return;
        }
        Entity e = mc.level.getEntity(data.entityId);
        if (e instanceof Wolf wolf && mc.screen == null) mc.setScreen(new WolfMenuScreen(wolf, data));
    }

    @Override
    protected void init() {
        int left = this.width / 2 - W / 2;
        int top = this.height / 2 - H / 2;
        WolfOrder[] orders = WolfOrder.values();
        // order buttons: follow, stay, protect, wander, return (two columns)
        for (int i = 0; i < orders.length; i++) {
            final int order = i;
            int x = left + 8 + (i % 2) * 88;
            int y = top + 124 + (i / 2) * 22;
            orderButtons[i] = addRenderableWidget(Button.builder(
                            Component.translatable("screen.wolfwalkers.wolf.order." + orders[i].name().toLowerCase()),
                            b -> send(order))
                    .bounds(x, y, 86, 20).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("screen.wolfwalkers.wolf.talk"),
                b -> ModNetwork.CHANNEL.sendToServer(new WolfOrderPacket(entityId, WolfOrderPacket.TALK)))
                .bounds(left + 8 + 88, top + 124 + 2 * 22, 86, 20).build());
        breedButton = addRenderableWidget(Button.builder(Component.translatable("screen.wolfwalkers.wolf.breed"),
                b -> ModNetwork.CHANNEL.sendToServer(new WolfOrderPacket(entityId, WolfOrderPacket.BREED)))
                .bounds(left + 8, top + 124 + 3 * 22, 86, 20).build());
        noBreedButton = addRenderableWidget(Button.builder(Component.translatable("screen.wolfwalkers.wolf.nobreed"),
                b -> ModNetwork.CHANNEL.sendToServer(new WolfOrderPacket(entityId, WolfOrderPacket.NO_BREED)))
                .bounds(left + 8 + 88, top + 124 + 3 * 22, 86, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.wolfwalkers.npc.leave"), b -> this.onClose())
                .bounds(left + 8, top + 124 + 4 * 22, 174, 20).build());
        updateButtons();
    }

    private void updateButtons() {
        if (breedButton != null) { breedButton.active = data.inLove; noBreedButton.active = data.inLove; }
        for (int i = 0; i < orderButtons.length; i++) {
            if (orderButtons[i] == null) continue;
            boolean current = i == data.order;
            boolean noHome = WolfOrder.values()[i] == WolfOrder.RETURN && !data.hasHome && data.packSize == 0;
            orderButtons[i].active = !current && !noHome;
        }
    }

    private void send(int order) {
        ModNetwork.CHANNEL.sendToServer(new WolfOrderPacket(entityId, order));
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        Entity e = mc.level == null ? null : mc.level.getEntity(entityId);
        if (e == null || e.isRemoved() || mc.player == null || mc.player.distanceToSqr(e) > 64.0D) {
            this.onClose();
            return;
        }
        if (--refreshIn <= 0) {
            refreshIn = 20;
            send(-1);               // just fresh numbers
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        int cx = this.width / 2;
        int left = cx - W / 2;
        int top = this.height / 2 - H / 2;
        g.fill(left - 1, top - 1, left + W + 1, top + H + 1, 0xFF000000);
        g.fill(left, top, left + W, top + H, 0xE0302418);

        g.drawCenteredString(this.font, this.title, cx, top + 8, 0xFFFFFF);
        Component pack = data.packSize > 0
                ? Component.translatable("screen.wolfwalkers.wolf.pack", data.packSize)
                : Component.translatable("screen.wolfwalkers.wolf.nopack");
        g.drawCenteredString(this.font, pack, cx, top + 20, 0xC8B89A);
        g.drawCenteredString(this.font, Component.translatable("screen.wolfwalkers.wolf.current",
                Component.translatable("screen.wolfwalkers.wolf.order."
                        + WolfOrder.values()[Math.floorMod(data.order, WolfOrder.values().length)].name().toLowerCase())),
                cx, top + 32, 0xE8D9B5);

        int y = top + 48;
        bar(g, left + 8, y, "health", Math.round(data.health * 100.0F / Math.max(1.0F, data.maxHealth)),
                Math.round(data.health) + "/" + Math.round(data.maxHealth));
        bar(g, left + 8, y + 14, "hunger", data.hunger, data.hunger + "");
        bar(g, left + 8, y + 28, "thirst", data.thirst, data.thirst + "");
        bar(g, left + 8, y + 42, "energy", data.energy, data.energy + "");
        bar(g, left + 8, y + 56, "company", data.company, data.company + "");
        if (data.inLove) {                                    // the hearts are showing
            g.drawCenteredString(this.font, Component.translatable("screen.wolfwalkers.wolf.in_love"), cx, top + 114, 0xF07AA0);
        } else {
            g.drawCenteredString(this.font, Component.translatable("screen.wolfwalkers.wolf.not_in_love"), cx, top + 114, 0x8A7A62);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void bar(GuiGraphics g, int x, int y, String key, int percent, String text) {
        int value = Math.max(0, Math.min(100, percent));
        g.drawString(this.font, Component.translatable("screen.wolfwalkers.wolf.need." + key), x, y + 1, 0xE8D9B5, false);
        int bx = x + 62, bw = 90;
        int color = value < 15 ? 0xFFC0392B : value < 35 ? 0xFFE08A1E : 0xFF6FAE48;
        g.fill(bx - 1, y, bx + bw + 1, y + 10, 0xFF000000);
        g.fill(bx, y + 1, bx + bw, y + 9, 0xFF3A2E20);
        g.fill(bx, y + 1, bx + bw * value / 100, y + 9, color);
        g.drawString(this.font, text, bx + bw + 4, y + 1, 0xFFFFFF, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
