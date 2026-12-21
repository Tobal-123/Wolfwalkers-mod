package com.example.wolfwalkers.client;

import com.example.wolfwalkers.network.ModNetwork;
import com.example.wolfwalkers.network.OpenVillagerTalkPacket;
import com.example.wolfwalkers.network.VillagerReplyPacket;
import com.example.wolfwalkers.network.VillagerTalkClosePacket;
import com.example.wolfwalkers.network.VillagerTalkPacket;
import com.example.wolfwalkers.village.VillageMood;
import com.example.wolfwalkers.village.VillageStanding;
import com.example.wolfwalkers.village.VillagerTalk;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.npc.AbstractVillager;
import com.example.wolfwalkers.entity.WolfwalkerNpc;

import java.util.List;

/**
 * Everyday conversation with a villager or wolfwalker (right-click): what the villager says in a box, what the village thinks
 * of wolfwalkers (a bar) and of YOU (a word: stranger, esteemed...), six things to ask (day, news, work, weather,
 * wolfwalkers, trade) and a wide button to offer help (it turns into "About your errand" while you carry one from this
 * villager). The answers come from the server (see VillagerTalk and VillagerFavors); this screen only shows them.
 */
public class VillagerTalkScreen extends Screen {
    private static final int W = 280;
    private static final int H = 296;
    private static final int PAD = 12;
    private static final int SPEECH_LINES = 5;

    private final int entityId;
    private final int voters;
    private final int lovePct;
    private int standing;
    private boolean favorActive;
    private Button favorButton;
    private Button messageButton;
    private Button leaveButton;
    /** Job of the villager that sent a message for this one ("" = none): shows the "Message from ..." button. */
    private String messageFrom;
    private Component speech = Component.empty();
    private int aliveTicks;

    private VillagerTalkScreen(AbstractVillager villager, int voters, int lovePct, int standing, boolean favorActive, String messageFrom) {
        super(villager.getDisplayName());
        this.messageFrom = messageFrom;
        this.entityId = villager.getId();
        this.voters = voters;
        this.lovePct = lovePct;
        this.standing = standing;
        this.favorActive = favorActive;
    }

    public static void open(OpenVillagerTalkPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getEntity(msg.entityId) instanceof AbstractVillager villager) {
            mc.setScreen(new VillagerTalkScreen(villager, msg.voters, msg.lovePct, msg.standing, msg.favorActive, msg.messageFrom));
        }
    }

    public static void reply(VillagerReplyPacket msg) {
        if (Minecraft.getInstance().screen instanceof VillagerTalkScreen screen && screen.entityId == msg.entityId) {
            screen.speech = msg.line;
            screen.standing = msg.standing;
            screen.favorActive = msg.favorActive;
            screen.messageFrom = msg.messageFrom;
            if (screen.favorButton != null) screen.favorButton.setMessage(screen.favorLabel());
            screen.updateMessageButton();
        }
    }

    private Component favorLabel() {
        return Component.translatable(this.favorActive ? "screen.wolfwalkers.talk.favor.report" : "screen.wolfwalkers.talk.favor");
    }

    @Override
    protected void init() {
        int left = this.width / 2 - W / 2 + PAD;
        int top = this.height / 2 - H / 2;
        int col = (W - PAD * 2 - 6) / 2;
        int rowY = top + 128;
        addTopic("screen.wolfwalkers.talk.day", VillagerTalk.DAY, left, rowY, col);
        addTopic("screen.wolfwalkers.talk.news", VillagerTalk.NEWS, left + col + 6, rowY, col);
        addTopic("screen.wolfwalkers.talk.work", VillagerTalk.WORK, left, rowY + 22, col);
        addTopic("screen.wolfwalkers.talk.weather", VillagerTalk.WEATHER, left + col + 6, rowY + 22, col);
        // a wolfwalker knows what it is: nobody asks it "and the wolfwalkers?"; its trade button takes the whole row
        boolean wolfwalker = currentVillager() instanceof WolfwalkerNpc;
        if (!wolfwalker) addTopic("screen.wolfwalkers.talk.wolves", VillagerTalk.WOLVES, left, rowY + 44, col);
        Button trade = addTopic("screen.wolfwalkers.talk.trade", VillagerTalk.TRADE,
                wolfwalker ? left : left + col + 6, rowY + 44, wolfwalker ? col * 2 + 6 : col);
        if (currentVillager() == null || currentVillager().isBaby()) trade.active = false;
        // offer to help: children answer it too (they send you to a grown-up), so it is never disabled
        this.favorButton = addRenderableWidget(Button.builder(favorLabel(),
                b -> ModNetwork.CHANNEL.sendToServer(new VillagerTalkPacket(entityId, VillagerTalk.FAVOR)))
                .bounds(left, rowY + 66, W - PAD * 2, 20).build());
        // exclusive to message errands: only there while the player carries a message for this villager
        // a game of chess: the villager plays at its own level, on a board near it (see chess/ChessChallenge)
        addRenderableWidget(Button.builder(Component.translatable("screen.wolfwalkers.talk.chess"),
                b -> ModNetwork.CHANNEL.sendToServer(new VillagerTalkPacket(entityId, VillagerTalk.CHESS)))
                .bounds(left, rowY + 88, W - PAD * 2, 20).build());
        this.messageButton = addRenderableWidget(Button.builder(messageLabel(),
                b -> ModNetwork.CHANNEL.sendToServer(new VillagerTalkPacket(entityId, VillagerTalk.MESSAGE)))
                .bounds(left, rowY + 110, W - PAD * 2, 20).build());
        this.leaveButton = addRenderableWidget(Button.builder(Component.translatable("screen.wolfwalkers.talk.leave"), b -> this.onClose())
                .bounds(left, rowY + 112, W - PAD * 2, 20).build());
        updateMessageButton();
    }

    private Component messageLabel() {
        return Component.translatable("screen.wolfwalkers.talk.message",
                VillagerTalk.jobName(this.messageFrom.isEmpty() ? "none" : this.messageFrom))
                .withStyle(ChatFormatting.GOLD);
    }

    /** The button exists only while there is a message to hand over; "Leave" moves down to make room for it. */
    private void updateMessageButton() {
        if (this.messageButton == null || this.leaveButton == null) return;
        boolean has = !this.messageFrom.isEmpty();
        this.messageButton.visible = has;
        this.messageButton.active = has;
        this.messageButton.setMessage(messageLabel());
        this.leaveButton.setY(this.height / 2 - H / 2 + 128 + (has ? 134 : 112));
    }

    private Button addTopic(String key, int topic, int x, int y, int width) {
        Button button = Button.builder(Component.translatable(key), b -> {
            ModNetwork.CHANNEL.sendToServer(new VillagerTalkPacket(entityId, topic));
            if (topic == VillagerTalk.TRADE) this.onClose();   // the trading window opens from the server
        }).bounds(x, y, width, 20).build();
        return addRenderableWidget(button);
    }

    private AbstractVillager currentVillager() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.getEntity(entityId) instanceof AbstractVillager v && v.isAlive() ? v : null;
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        AbstractVillager villager = currentVillager();
        if (villager == null || mc.player == null || mc.player.distanceToSqr(villager) > 64.0D) {
            this.onClose();
            return;
        }
        // the server keeps the villager still only while it hears from the screen: a sign of life every 10 seconds
        if (++this.aliveTicks % 200 == 0) {
            ModNetwork.CHANNEL.sendToServer(new VillagerTalkClosePacket(entityId, true));
        }
    }

    /** Whatever closes the screen (Leave, Esc, trade, distance), the villager is told it may walk again. */
    @Override
    public void removed() {
        ModNetwork.CHANNEL.sendToServer(new VillagerTalkClosePacket(entityId, false));
        super.removed();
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

        // what the villager says
        int boxTop = top + 22;
        g.fill(left + PAD, boxTop, left + W - PAD, boxTop + SPEECH_LINES * 10 + 8, 0x80000000);
        List<FormattedCharSequence> lines = this.font.split(this.speech, W - PAD * 2 - 8);
        for (int i = 0; i < Math.min(SPEECH_LINES, lines.size()); i++) {
            g.drawString(this.font, lines.get(i), left + PAD + 4, boxTop + 4 + i * 10, 0xF2E6C9, false);
        }

        // what the village thinks of wolfwalkers
        int barTop = top + 86;
        int barLeft = left + PAD;
        int barWidth = W - PAD * 2;
        if (currentVillager() instanceof WolfwalkerNpc) {
            // a wolfwalker has no "what we think of wolfwalkers" bar
        } else if (this.voters >= VillageMood.MIN_VOTERS) {
            int hatePct = 100 - this.lovePct;
            g.drawCenteredString(this.font, Component.translatable("screen.wolfwalkers.talk.mood", this.lovePct, hatePct),
                    cx, barTop, 0xC8B89A);
            int filled = barWidth * this.lovePct / 100;
            g.fill(barLeft - 1, barTop + 12, barLeft + barWidth + 1, barTop + 22, 0xFF000000);
            g.fill(barLeft, barTop + 13, barLeft + filled, barTop + 21, 0xFFB066D9);
            g.fill(barLeft + filled, barTop + 13, barLeft + barWidth, barTop + 21, 0xFFB03030);
        } else {
            g.drawCenteredString(this.font, Component.translatable("screen.wolfwalkers.talk.mood.unknown"),
                    cx, barTop + 8, 0x8F8470);
        }

        // what the village thinks of the player
        int tier = VillageStanding.tier(this.standing);
        String signed = (this.standing > 0 ? "+" : "") + this.standing;
        g.drawCenteredString(this.font, Component.translatable("screen.wolfwalkers.talk.standing",
                        Component.translatable("screen.wolfwalkers.talk.standing." + tier), signed),
                cx, top + 112, tier <= 1 ? 0xE06666 : tier == 2 ? 0xC8B89A : 0xE8C766);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
