package com.example.wolfwalkers.client;

import com.example.wolfwalkers.network.ModNetwork;
import com.example.wolfwalkers.network.QuestAbandonPacket;
import com.example.wolfwalkers.network.QuestListPacket;
import com.example.wolfwalkers.network.QuestListRequestPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;
import java.util.UUID;

/**
 * "My errands": every errand the player has accepted from the villagers and not handed in yet, with a "Give up" button on
 * each. It opens with a key (ñ by default, rebindable in Controls: see {@link ClientKeys#QUESTS}), from anywhere. The list
 * comes from the server (QuestListPacket); giving up asks twice, so a stray click does not cost you the errand.
 */
public class QuestLogScreen extends Screen {
    private static final int W = 280;
    private static final int H = 250;
    private static final int PAD = 12;
    private static final int ROW = 48;
    private static final int BUTTON = 66;

    /** The errands the server sent (null until the answer arrives). */
    private List<QuestListPacket.Entry> quests;
    /** The errand whose "Give up" was pressed once: pressing it again confirms. */
    private UUID confirm;

    public QuestLogScreen() {
        super(Component.translatable("screen.wolfwalkers.quests.title"));
    }

    public static void questList(QuestListPacket msg) {
        if (Minecraft.getInstance().screen instanceof QuestLogScreen screen) screen.apply(msg.entries);
    }

    private void apply(List<QuestListPacket.Entry> list) {
        this.quests = list;
        if (this.confirm != null && list.stream().noneMatch(e -> e.villager().equals(this.confirm))) this.confirm = null;
        this.rebuild();
    }

    private void rebuild() {
        this.clearWidgets();
        this.init();
    }

    @Override
    protected void init() {
        if (this.quests == null) ModNetwork.CHANNEL.sendToServer(new QuestListRequestPacket());   // first time only
        int left = this.width / 2 - W / 2 + PAD;
        int top = this.height / 2 - H / 2;
        int inner = W - PAD * 2;
        if (this.quests != null) {
            for (int i = 0; i < this.quests.size(); i++) {
                UUID id = this.quests.get(i).villager();
                boolean sure = id.equals(this.confirm);
                addRenderableWidget(Button.builder(Component.translatable(sure ? "screen.wolfwalkers.quests.sure"
                                : "screen.wolfwalkers.quests.abandon"), b -> {
                            if (id.equals(this.confirm)) {
                                this.confirm = null;
                                ModNetwork.CHANNEL.sendToServer(new QuestAbandonPacket(id));
                            } else {
                                this.confirm = id;
                                this.rebuild();
                            }
                        })
                        .bounds(left + inner - BUTTON, top + 22 + i * ROW + 13, BUTTON, 20).build());
            }
        }
        addRenderableWidget(Button.builder(Component.translatable("screen.wolfwalkers.quests.close"), b -> this.onClose())
                .bounds(left, top + H - 28, inner, 20).build());
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ClientKeys.QUESTS.matches(keyCode, scanCode)) {      // the same key closes it
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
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
        if (this.quests == null || this.quests.isEmpty()) {
            g.drawCenteredString(this.font, Component.translatable(this.quests == null
                    ? "screen.wolfwalkers.quests.loading" : "screen.wolfwalkers.quests.none"), cx, top + 60, 0xC8B89A);
        } else {
            int textWidth = W - PAD * 2 - BUTTON - 14;
            for (int i = 0; i < this.quests.size(); i++) {
                QuestListPacket.Entry quest = this.quests.get(i);
                int y = top + 22 + i * ROW;
                g.fill(left + PAD, y, left + W - PAD, y + ROW - 2, 0x80000000);
                List<FormattedCharSequence> title = this.font.split(quest.title(), textWidth);
                for (int l = 0; l < Math.min(2, title.size()); l++) {
                    g.drawString(this.font, title.get(l), left + PAD + 4, y + 4 + l * 10, 0xF2E6C9, false);
                }
                List<FormattedCharSequence> detail = this.font.split(quest.detail(), textWidth);
                for (int l = 0; l < Math.min(2, detail.size()); l++) {
                    g.drawString(this.font, detail.get(l), left + PAD + 4, y + 26 + l * 10, 0xA89C80, false);
                }
            }
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
