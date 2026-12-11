package com.example.wolfwalkers.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * The Book of the Moon as an open book: an illustration on the left page and the text on the right page.
 * Texts are the language keys book.wolfwalkers.moon.N; illustrations are textures/gui/book/page_N.png (64x64,
 * made by generate_totem_art.py, replace them with your own art if you like).
 */
public class MoonBookScreen extends Screen {
    public static final int PAGES = 14;
    private static final int W = 292, H = 190;
    private int page = 0;
    private Button prev, next;

    private MoonBookScreen() {
        super(Component.translatable("item.wolfwalkers.moon_book"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new MoonBookScreen());
    }

    @Override
    protected void init() {
        int left = this.width / 2 - W / 2, top = this.height / 2 - H / 2;
        prev = addRenderableWidget(Button.builder(Component.literal("<"), b -> turn(-1)).bounds(left + 16, top + H - 26, 24, 16).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"), b -> turn(1)).bounds(left + W - 40, top + H - 26, 24, 16).build());
        updateButtons();
    }

    private void turn(int d) {
        int np = Math.max(0, Math.min(PAGES - 1, page + d));
        if (np != page) {
            page = np;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        }
        updateButtons();
    }

    private void updateButtons() {
        if (prev != null) prev.visible = page > 0;
        if (next != null) next.visible = page < PAGES - 1;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 263 || key == 65) { turn(-1); return true; }      // left arrow / A
        if (key == 262 || key == 68) { turn(1); return true; }       // right arrow / D
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g);
        int left = this.width / 2 - W / 2, top = this.height / 2 - H / 2;

        // leather cover, two parchment pages and the spine in the middle
        g.fill(left - 4, top - 4, left + W + 4, top + H + 4, 0xFF1E120A);
        g.fill(left - 2, top - 2, left + W + 2, top + H + 2, 0xFF5B3A1E);
        g.fill(left, top, left + W / 2, top + H, 0xFFE9DCB6);
        g.fill(left + W / 2, top, left + W, top + H, 0xFFEFE3BF);
        g.fill(left + W / 2 - 2, top, left + W / 2 + 2, top + H, 0xFFB89B64);
        g.fill(left + W / 2 - 6, top, left + W / 2 - 2, top + H, 0x22000000);
        g.fill(left + W / 2 + 2, top, left + W / 2 + 6, top + H, 0x14000000);

        // left page: the illustration in a little frame
        int ix = left + (W / 2 - 112) / 2, iy = top + 20;
        g.fill(ix - 3, iy - 3, ix + 115, iy + 115, 0xFF3A2814);
        g.fill(ix - 1, iy - 1, ix + 113, iy + 113, 0xFFC9A96A);
        ResourceLocation art = new ResourceLocation("wolfwalkers", "textures/gui/book/page_" + (page + 1) + ".png");
        g.blit(art, ix, iy, 112, 112, 0, 0, 64, 64, 64, 64);
        g.drawCenteredString(this.font, Component.translatable("item.wolfwalkers.moon_book"), left + W / 4, top + 6, 0x6B4A22);

        // right page: the text
        List<FormattedCharSequence> lines = this.font.split(Component.translatable("book.wolfwalkers.moon." + (page + 1)), W / 2 - 34);
        int ty = top + 14;
        for (int i = 0; i < Math.min(lines.size(), 14); i++) {
            g.drawString(this.font, lines.get(i), left + W / 2 + 16, ty + i * 9, 0x2A1A0A, false);
        }
        g.drawCenteredString(this.font, Component.literal((page + 1) + " / " + PAGES), left + W * 3 / 4, top + H - 22, 0x7A5A32);
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
