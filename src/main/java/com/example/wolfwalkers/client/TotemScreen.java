package com.example.wolfwalkers.client;

import com.example.wolfwalkers.network.ModNetwork;
import com.example.wolfwalkers.network.TotemActionPacket;
import com.example.wolfwalkers.network.TotemDataPacket;
import com.example.wolfwalkers.totem.TotemPower;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * The menu of the Totem of Wisdom. Top: how many wolves are bound, the level and the progress to the next one.
 * Two tabs:
 *  - Powers: the five powers (active / dormant / claimable / locked); click one to read it, claim it or call back a fallen wolf.
 *  - Wolves: one card per bound wolf with its health and needs, whether it is at home, where it is relative to you
 *    (distance, compass direction, above or below, refreshed every second), and two buttons: "Find" (the wolf glows
 *    for 15 s, through walls) and "Home" (it goes back to the totem). Two more buttons do the same for the whole pack.
 * Everything that changes the world is done by the server; this class only draws and sends clicks.
 */
public class TotemScreen extends Screen {
    private static final ResourceLocation ICONS = new ResourceLocation("wolfwalkers", "textures/gui/totem_icons.png");
    private static final int W = 272, H = 262;
    private static final int[] ICON_OF_POWER = {0, 1, 2, 3, 4};   // heart, plus, shield, wolf, moon
    private static final int ICON_LOCK = 5, ICON_CHECK = 6, ICON_PAW = 7;

    private TotemDataPacket data;
    private int selected = 0;
    private int refreshIn = 20;
    private Button actionButton, tabPowers, tabWolves, pagePrev, pageNext, locateAll, recallAll;
    private int tab = 0, wolfPage = 0;
    private static final int PER_PAGE = 4, ROW_H = 31, LIST_TOP = 108;
    private static final String[] COMPASS = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};

    private TotemScreen(TotemDataPacket data) {
        super(Component.translatable("block.wolfwalkers.pack_totem"));
        this.data = data;
    }

    public static void receive(TotemDataPacket data) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof TotemScreen open && open.data.pos.equals(data.pos)) {
            open.data = data;
            open.updateButton();
        } else if (mc.screen == null) {
            mc.setScreen(new TotemScreen(data));
        }
    }

    // ------------------------------------------------------------------ state of one power
    private enum State { ACTIVE, DORMANT, CLAIMABLE, LOCKED }

    private State stateOf(TotemPower p) {
        boolean big = data.level >= p.level;
        boolean claimed = (data.claimedMask & (1 << p.ordinal())) != 0;
        if (!p.needsClaim) return big ? State.ACTIVE : State.LOCKED;
        if (claimed) return big ? State.ACTIVE : State.DORMANT;      // claimed, but the pack is too small right now
        return big ? State.CLAIMABLE : State.LOCKED;
    }

    // ------------------------------------------------------------------ layout
    @Override
    protected void init() {
        int left = this.width / 2 - W / 2, top = this.height / 2 - H / 2;
        actionButton = addRenderableWidget(Button.builder(Component.empty(), b -> act()).bounds(left + 10, top + H - 26, 150, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.wolfwalkers.npc.leave"), b -> onClose())
                .bounds(left + W - 90, top + H - 26, 80, 20).build());
        tabPowers = addRenderableWidget(Button.builder(Component.translatable("screen.wolfwalkers.totem.tab.powers"), b -> setTab(0))
                .bounds(left + W - 108, top + 30, 48, 14).build());
        tabWolves = addRenderableWidget(Button.builder(Component.translatable("screen.wolfwalkers.totem.tab.wolves"), b -> setTab(1))
                .bounds(left + W - 58, top + 30, 48, 14).build());
        pagePrev = addRenderableWidget(Button.builder(Component.literal("<"), b -> { wolfPage = Math.max(0, wolfPage - 1); })
                .bounds(left + 10, top + H - 26, 22, 20).build());
        pageNext = addRenderableWidget(Button.builder(Component.literal(">"), b -> {
            if ((wolfPage + 1) * PER_PAGE < data.bound.size()) wolfPage++;
        }).bounds(left + 36, top + H - 26, 22, 20).build());
        int half = (W - 24) / 2;
        locateAll = addRenderableWidget(Button.builder(Component.translatable("screen.wolfwalkers.totem.locate_all"),
                b -> ModNetwork.CHANNEL.sendToServer(new TotemActionPacket(data.pos, TotemActionPacket.LOCATE_ALL)))
                .bounds(left + 12, top + 78, half - 2, 14).build());
        recallAll = addRenderableWidget(Button.builder(Component.translatable("screen.wolfwalkers.totem.recall_all"),
                b -> ModNetwork.CHANNEL.sendToServer(new TotemActionPacket(data.pos, TotemActionPacket.RECALL_ALL)))
                .bounds(left + 12 + half + 2, top + 78, half - 2, 14).build());
        setTab(tab);
    }

    private void setTab(int t) {
        tab = t;
        if (tabPowers != null) { tabPowers.active = t != 0; tabWolves.active = t != 1; }
        if (pagePrev != null) { pagePrev.visible = t == 1; pageNext.visible = t == 1; }
        if (locateAll != null) { locateAll.visible = t == 1; recallAll.visible = t == 1; }
        refreshBulk();
        updateButton();
    }

    private void refreshBulk() {
        if (locateAll == null) return;
        boolean any = data.isOwner && !data.bound.isEmpty();
        locateAll.active = any;
        recallAll.active = any;
    }

    private void updateButton() {
        if (actionButton == null) return;
        refreshBulk();
        TotemPower p = TotemPower.values()[selected];
        State st = stateOf(p);
        boolean revive = p == TotemPower.ADVANCED && st == State.ACTIVE;
        if (revive) {
            actionButton.setMessage(data.reviveLeftTicks > 0
                    ? Component.translatable("screen.wolfwalkers.totem.revive_wait", data.fallen, (data.reviveLeftTicks / 20 + 59) / 60)
                    : Component.translatable("screen.wolfwalkers.totem.revive", data.fallen));
            actionButton.active = data.isOwner && data.fallen > 0 && data.reviveLeftTicks == 0;
        } else {
            actionButton.setMessage(Component.translatable("screen.wolfwalkers.totem.claim"));
            actionButton.active = data.isOwner && st == State.CLAIMABLE;
        }
        actionButton.visible = p.needsClaim && tab == 0;
    }

    private void act() {
        TotemPower p = TotemPower.values()[selected];
        boolean revive = p == TotemPower.ADVANCED && stateOf(p) == State.ACTIVE;
        ModNetwork.CHANNEL.sendToServer(new TotemActionPacket(data.pos, revive ? TotemActionPacket.REVIVE : p.ordinal()));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (tab == 1 && data.isOwner && button == 0) {
            int left = this.width / 2 - W / 2, top = this.height / 2 - H / 2;
            int from = wolfPage * PER_PAGE;
            for (int i = from; i < Math.min(data.bound.size(), from + PER_PAGE); i++) {
                int y = top + LIST_TOP + (i - from) * ROW_H;
                if (my >= y + 19 && my < y + 29) {
                    int slot = i;
                    if (mx >= left + W - 94 && mx < left + W - 52) {
                        ModNetwork.CHANNEL.sendToServer(new TotemActionPacket(data.pos, TotemActionPacket.LOCATE + slot));
                        return true;
                    }
                    if (mx >= left + W - 50 && mx < left + W - 12) {
                        ModNetwork.CHANNEL.sendToServer(new TotemActionPacket(data.pos, TotemActionPacket.RECALL + slot));
                        return true;
                    }
                }
            }
        }
        if (tab != 0) return super.mouseClicked(mx, my, button);
        int left = this.width / 2 - W / 2, top = this.height / 2 - H / 2;
        for (int i = 0; i < 5; i++) {
            int y = top + 80 + i * 20;
            if (mx >= left + 10 && mx < left + W - 10 && my >= y && my < y + 19) {
                selected = i;
                updateButton();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (tab == 1 && data.bound.size() > PER_PAGE) {
            int last = (data.bound.size() - 1) / PER_PAGE;
            wolfPage = Math.max(0, Math.min(last, wolfPage + (delta < 0 ? 1 : -1)));
            return true;
        }
        return super.mouseScrolled(mx, my, delta);
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.distanceToSqr(data.pos.getX() + 0.5D, data.pos.getY() + 0.5D, data.pos.getZ() + 0.5D) > 64.0D) {
            onClose();
            return;
        }
        if (--refreshIn <= 0) {
            refreshIn = 20;
            ModNetwork.CHANNEL.sendToServer(new TotemActionPacket(data.pos, -1));
        }
    }

    // ------------------------------------------------------------------ drawing
    private void icon(GuiGraphics g, int index, int x, int y) {
        g.blit(ICONS, x, y, index * 16, 0, 16, 16, 128, 16);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g);
        int cx = this.width / 2, left = cx - W / 2, top = this.height / 2 - H / 2;

        // forest-green panel with a bark border and a vine of little leaves along the edge
        g.fill(left - 3, top - 3, left + W + 3, top + H + 3, 0xFF1B120A);
        g.fill(left - 1, top - 1, left + W + 1, top + H + 1, 0xFF5A3E22);
        g.fill(left, top, left + W, top + H, 0xF0142A1E);
        for (int x = left + 2; x < left + W - 2; x += 6) {
            int off = (x / 6) % 2 == 0 ? 0 : 2;
            g.fill(x, top + 1 + off, x + 3, top + 3 + off, 0xFF4F8A3C);
            g.fill(x, top + H - 3 - off, x + 3, top + H - 1 - off, 0xFF4F8A3C);
        }

        icon(g, 4, left + 10, top + 8);
        icon(g, 4, left + W - 26, top + 8);
        g.drawCenteredString(this.font, this.title, cx, top + 10, 0xF6E7B0);
        Component keeper = data.ownerName.isEmpty() ? Component.empty() : Component.translatable("screen.wolfwalkers.totem.keeper", data.ownerName);
        g.drawCenteredString(this.font, keeper, cx, top + 22, 0x9DB88A);

        // wolves bound and level
        icon(g, ICON_PAW, left + 12, top + 32);
        g.drawString(this.font, Component.translatable("screen.wolfwalkers.totem.wolves", data.wolves, 20), left + 32, top + 32, 0xE8D9B5, false);
        g.drawString(this.font, Component.translatable("screen.wolfwalkers.totem.level", roman(data.level)), left + 32, top + 42,
                data.level == 0 ? 0xA07070 : 0xF6E7B0, false);

        // progress to the next level
        int bx = left + 12, by = top + 54, bw = W - 24;
        g.fill(bx - 1, by - 1, bx + bw + 1, by + 9, 0xFF000000);
        g.fill(bx, by, bx + bw, by + 8, 0xFF2A1E12);
        g.fill(bx, by, bx + bw * Math.min(20, data.wolves) / 20, by + 8, data.level >= 5 ? 0xFFF0C84A : 0xFF6FAE48);
        for (int i = 1; i < 5; i++) g.fill(bx + bw * i * 4 / 20, by, bx + bw * i * 4 / 20 + 1, by + 8, 0xFF0B0805);   // level marks
        Component next;
        if (data.level >= 5) {
            next = Component.translatable("screen.wolfwalkers.totem.maxed");
        } else {
            int needed = data.level * 4 + 1;                       // wolves for the next level: 1, 5, 9, 13, 17
            next = Component.translatable("screen.wolfwalkers.totem.next", needed, Math.max(0, needed - data.wolves));
        }
        g.drawCenteredString(this.font, next, cx, by + 10, 0xC8D8B0);

        if (tab == 1) {
            renderWolves(g, left, top, cx, mouseX, mouseY);
        } else {
        // the five powers
        for (int i = 0; i < 5; i++) {
            TotemPower p = TotemPower.values()[i];
            State st = stateOf(p);
            int y = top + 80 + i * 20;
            boolean sel = i == selected;
            g.fill(left + 10, y, left + W - 10, y + 19, sel ? 0xFF3A5A2C : 0xFF1F3A28);
            g.fill(left + 10, y, left + 12, y + 19, switch (st) {
                case ACTIVE -> 0xFF6FD060;
                case DORMANT -> 0xFFE0A030;
                case CLAIMABLE -> 0xFFF0E060;
                case LOCKED -> 0xFF606060;
            });
            icon(g, ICON_OF_POWER[i], left + 16, y + 1);
            g.drawString(this.font, Component.translatable("totem.wolfwalkers.power." + p.key()), left + 38, y + 1,
                    st == State.LOCKED ? 0x8A8A7A : 0xF6E7B0, false);
            g.drawString(this.font, Component.translatable("screen.wolfwalkers.totem.state." + st.name().toLowerCase()), left + 38, y + 10,
                    switch (st) {
                        case ACTIVE -> 0x8FE080;
                        case DORMANT -> 0xE8B050;
                        case CLAIMABLE -> 0xF0E878;
                        case LOCKED -> 0x909080;
                    }, false);
            g.drawString(this.font, Component.translatable("screen.wolfwalkers.totem.wolves_needed", p.wolvesNeeded), left + W - 78, y + 6,
                    data.wolves >= p.wolvesNeeded ? 0x8FE080 : 0xB09080, false);
            icon(g, st == State.LOCKED ? ICON_LOCK : st == State.ACTIVE ? ICON_CHECK : ICON_PAW, left + W - 30, y + 1);
        }

        // description of the selected power: what it does, what it needs
        TotemPower sel = TotemPower.values()[selected];
        int dy = top + 80 + 5 * 20 + 5;
        FormattedText text = Component.translatable("totem.wolfwalkers.power." + sel.key() + ".desc");
        List<FormattedCharSequence> lines = this.font.split(text, W - 24);
        for (int i = 0; i < Math.min(3, lines.size()); i++) g.drawString(this.font, lines.get(i), left + 12, dy + i * 10, 0xD8E0C8, false);
        }
        super.render(g, mouseX, mouseY, partial);
    }

    private static final int[] NEED_COLORS = {0xFFD04848, 0xFFE0A030, 0xFF4A90E0, 0xFFE8D850, 0xFFE070B0};
    private static final String[] NEED_KEYS = {"health", "hunger", "thirst", "energy", "company"};

    private static String ago(int seconds) {
        if (seconds < 60) return seconds + " s";
        if (seconds < 3600) return (seconds / 60) + " min";
        return (seconds / 3600) + " h";
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Where the wolf is, seen from the player: "34 m to the NE, 12 m above". Distances are in 3D, the way a wolf walks. */
    private Component whereIs(TotemDataPacket.WolfInfo w) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return Component.empty();
        double dx = w.x() + 0.5D - player.getX(), dz = w.z() + 0.5D - player.getZ(), dy = w.y() - player.getY();
        int meters = (int) Math.round(Math.sqrt(dx * dx + dz * dz + dy * dy));
        int idx = Math.floorMod((int) Math.round(Math.atan2(dx, -dz) / (Math.PI / 4.0D)), 8);
        Component text = Component.translatable("screen.wolfwalkers.totem.where", meters,
                Component.translatable("direction.wolfwalkers." + COMPASS[idx]));
        if (Math.abs(dy) >= 3.0D) {
            text = Component.empty().append(text).append(Component.translatable(
                    dy > 0 ? "screen.wolfwalkers.totem.above" : "screen.wolfwalkers.totem.below", (int) Math.abs(Math.round(dy))));
        }
        return text;
    }

    /** One card per wolf bound to this totem: state, needs, where it is, and the two buttons. */
    private void renderWolves(GuiGraphics g, int left, int top, int cx, int mouseX, int mouseY) {
        // legend of the five bars
        int lx = left + 12;
        for (int i = 0; i < 5; i++) {
            g.fill(lx, top + 98, lx + 6, top + 104, NEED_COLORS[i]);
            Component name = Component.translatable("screen.wolfwalkers.wolf.need." + NEED_KEYS[i]);
            g.drawString(this.font, name, lx + 9, top + 97, 0xC8D8B0, false);
            lx += 14 + this.font.width(name);
        }
        if (data.bound.isEmpty()) {
            g.drawCenteredString(this.font, Component.translatable("screen.wolfwalkers.totem.no_wolves"), cx, top + 130, 0xB0B090);
            g.drawCenteredString(this.font, Component.translatable("screen.wolfwalkers.totem.no_wolves.hint"), cx, top + 142, 0x8A9A78);
        }
        List<Component> tooltip = null;
        int from = wolfPage * PER_PAGE;
        for (int i = from; i < Math.min(data.bound.size(), from + PER_PAGE); i++) {
            var w = data.bound.get(i);
            int y = top + LIST_TOP + (i - from) * ROW_H;
            boolean hover = inside(mouseX, mouseY, left + 10, y, W - 20, ROW_H - 2);
            g.fill(left + 10, y, left + W - 10, y + ROW_H - 2, hover ? 0xFF28482F : 0xFF1F3A28);

            // state: at home / on its way home / out / not seen for a while
            int color;
            Component status;
            if (!w.loaded()) {
                color = 0xFF707060;
                status = Component.translatable("screen.wolfwalkers.totem.status.unseen", ago(w.ageSeconds()));
            } else if (w.atHome()) {
                color = 0xFF6FD060;
                status = Component.translatable("screen.wolfwalkers.totem.status.home");
            } else if (w.order() == 4) {
                color = 0xFFE0C040;
                status = Component.translatable("screen.wolfwalkers.totem.status.returning");
            } else {
                color = 0xFF4A90E0;
                status = Component.translatable("screen.wolfwalkers.totem.status.out");
            }
            g.fill(left + 10, y, left + 12, y + ROW_H - 2, color);
            g.drawString(this.font, this.font.plainSubstrByWidth(w.name(), 120), left + 16, y + 2, 0xF6E7B0, false);
            g.drawString(this.font, status, left + W - 14 - this.font.width(status), y + 2, 0xFF000000 | (color & 0xFFFFFF), false);

            int[] v = {w.health(), w.hunger(), w.thirst(), w.energy(), w.company()};
            for (int k = 0; k < 5; k++) {
                int bx = left + 16 + k * 48, by = y + 12, bw = 44;
                int val = Math.max(0, Math.min(100, v[k]));
                g.fill(bx - 1, by - 1, bx + bw + 1, by + 6, 0xFF000000);
                g.fill(bx, by, bx + bw, by + 5, 0xFF2A1E12);
                g.fill(bx, by, bx + bw * val / 100, by + 5, val < 20 ? 0xFFC0392B : NEED_COLORS[k]);
            }

            Component where = w.loaded() ? whereIs(w)
                    : Component.translatable("screen.wolfwalkers.totem.last", w.x(), w.y(), w.z());
            String shown = this.font.plainSubstrByWidth(where.getString(), data.isOwner ? 128 : 236);
            g.drawString(this.font, shown, left + 16, y + 21, w.loaded() ? 0xC8D8B0 : 0x9A9A88, false);

            if (data.isOwner) {
                button(g, left + W - 94, y + 19, 42, "screen.wolfwalkers.totem.btn.locate", mouseX, mouseY);
                button(g, left + W - 50, y + 19, 38, "screen.wolfwalkers.totem.btn.home", mouseX, mouseY);
            }
            if (hover && !inside(mouseX, mouseY, left + W - 94, y + 19, 82, 10)) {
                tooltip = new ArrayList<>();
                tooltip.add(Component.literal(w.name()));
                tooltip.add(Component.translatable("screen.wolfwalkers.totem.tip.coords", w.x(), w.y(), w.z()));
                tooltip.add(Component.translatable("screen.wolfwalkers.totem.tip.from_totem", w.homeDistance()));
            }
        }
        if (data.bound.size() > PER_PAGE) {
            g.drawString(this.font, (wolfPage + 1) + "/" + ((data.bound.size() - 1) / PER_PAGE + 1), left + 64, top + H - 20, 0xC8D8B0, false);
        }
        if (tooltip != null) g.renderComponentTooltip(this.font, tooltip, mouseX, mouseY);
    }

    private void button(GuiGraphics g, int x, int y, int w, String key, int mouseX, int mouseY) {
        boolean hover = inside(mouseX, mouseY, x, y, w, 10);
        g.fill(x, y, x + w, y + 10, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + 9, hover ? 0xFF5A8A3C : 0xFF3A5A2C);
        g.drawCenteredString(this.font, Component.translatable(key), x + w / 2, y + 1, 0xF6E7B0);
    }

    private static String roman(int n) {
        return switch (n) { case 1 -> "I"; case 2 -> "II"; case 3 -> "III"; case 4 -> "IV"; case 5 -> "V"; default -> "-"; };
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
