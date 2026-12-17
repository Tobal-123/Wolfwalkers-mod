package com.example.wolfwalkers.client;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * The Book of the Moon as an open book: an illustration on the left page and the text on the right page.
 * Pages that teach a recipe show it as a crafting grid, with the real items, read from the game's own recipes (so it is
 * always correct). Texts: book.wolfwalkers.moon.N. Illustrations: textures/gui/book/<art>.png (64x64).
 */
public class MoonBookScreen extends Screen {
    private record Page(String art, @Nullable String recipe) { }

    private static final Page[] PAGES = {
            new Page("page_1", null), new Page("page_2", "wolfwalker_brooch"), new Page("page_3", null), new Page("page_4", null),
            new Page("page_5", null), new Page("page_6", null), new Page("page_7", null), new Page("page_8", null),
            new Page("page_9", null), new Page("page_10", null), new Page("guard", null),
            new Page("salve", "healing_salve"), new Page("soup", "peace_soup"), new Page("bread", "pan_de_pascua"),
            new Page("cookie", "gingerbread_cookie"), new Page("book", "moon_book"),
            new Page("page_12", null), new Page("page_13", null),
            new Page("mother", "pack_totem"), new Page("staff", "pack_staff"), new Page("bed", "straw_bed"),
            new Page("armor", "iron_wolf_armor"), new Page("trims", null),
            new Page("breed", null), new Page("cave", null), new Page("ruins", null), new Page("home", null),
            // village life (1.8.0 / 1.9.0): talking, opinions, children, favours, standing, trust, raids
            new Page("village_talk", null), new Page("village_opinion", null), new Page("preachers", null), new Page("village_kids", null),
            new Page("village_favor", null), new Page("village_standing", null), new Page("village_trust", null),
            new Page("village_raid", null),
            // reputation (1.9.1): the side bar, the two extremes, angry raids
            new Page("village_bar", null), new Page("village_extremes", null), new Page("village_angry", null),
            // 1.10 (Over the Hedge): hunters and raid waves
            new Page("village_angry", null), new Page("village_raid", null)
    };
    public static final int PAGE_COUNT = PAGES.length;
    private static final int W = 292, H = 190;
    /** Lines of text that fit on the right page above the page number (9 px each, from y = 14). */
    private static final int MAX_LINES = 17;

    private int page = 0;
    private Button prev, next;
    private ItemStack hovered = ItemStack.EMPTY;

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
        int np = Math.max(0, Math.min(PAGE_COUNT - 1, page + d));
        if (np != page) {
            page = np;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        }
        updateButtons();
    }

    private void updateButtons() {
        if (prev != null) prev.visible = page > 0;
        if (next != null) next.visible = page < PAGE_COUNT - 1;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 263 || key == 65) { turn(-1); return true; }      // left arrow / A
        if (key == 262 || key == 68) { turn(1); return true; }       // right arrow / D
        return super.keyPressed(key, scan, mods);
    }

    // ------------------------------------------------------------------ a recipe drawn as a crafting grid
    private void drawSlot(GuiGraphics g, int x, int y, int size) {
        g.fill(x, y, x + size, y + size, 0xFF373737);                       // dark top/left edge
        g.fill(x + 1, y + 1, x + size, y + size, 0xFFFFFFFF);               // light bottom/right edge
        g.fill(x + 1, y + 1, x + size - 1, y + size - 1, 0xFF8B8B8B);       // inside
    }

    private void drawStack(GuiGraphics g, ItemStack stack, int x, int y, int mx, int my, int size) {
        if (stack.isEmpty()) return;
        int ox = (size - 16) / 2;
        g.renderItem(stack, x + ox, y + ox);
        g.renderItemDecorations(this.font, stack, x + ox, y + ox);
        if (mx >= x && mx < x + size && my >= y && my < y + size) hovered = stack;
    }

    private void drawRecipe(GuiGraphics g, String id, int x, int y, int mx, int my) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Optional<? extends Recipe<?>> found = mc.level.getRecipeManager().byKey(new ResourceLocation("wolfwalkers", id));
        if (found.isEmpty()) return;
        Recipe<?> recipe = found.get();
        int pw = 128, ph = 66;
        g.fill(x, y, x + pw, y + ph, 0xFF000000);
        g.fill(x + 1, y + 1, x + pw - 1, y + ph - 1, 0xFFC6C6C6);
        g.drawString(this.font, Component.translatable("book.wolfwalkers.recipe"), x + 4, y - 10, 0x6B4A22, false);

        int gx = x + 6, gy = y + 6;
        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++) drawSlot(g, gx + c * 18, gy + r * 18, 18);
        int cycle = (int) (Util.getMillis() / 1000L);
        List<Ingredient> ings = recipe.getIngredients();
        int w = recipe instanceof ShapedRecipe sr ? sr.getWidth() : 3;
        for (int i = 0; i < ings.size(); i++) {
            ItemStack[] options = ings.get(i).getItems();
            if (options.length == 0) continue;
            int col = recipe instanceof ShapedRecipe ? i % w : i % 3;
            int row = recipe instanceof ShapedRecipe ? i / w : i / 3;
            drawStack(g, options[cycle % options.length], gx + col * 18, gy + row * 18, mx, my, 18);
        }
        // arrow
        int ax = gx + 58, ay = gy + 22;
        g.fill(ax, ay + 4, ax + 14, ay + 9, 0xFF8B8B8B);
        for (int i = 0; i < 6; i++) g.fill(ax + 14 + i, ay + 6 - i, ax + 15 + i, ay + 7 + i, 0xFF8B8B8B);
        // result
        drawSlot(g, x + pw - 30, gy + 14, 24);
        drawStack(g, recipe.getResultItem(mc.level.registryAccess()), x + pw - 30, gy + 14, mx, my, 24);
    }

    // ------------------------------------------------------------------ drawing
    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g);
        hovered = ItemStack.EMPTY;
        int left = this.width / 2 - W / 2, top = this.height / 2 - H / 2;

        // leather cover, two parchment pages and the spine in the middle
        g.fill(left - 4, top - 4, left + W + 4, top + H + 4, 0xFF1E120A);
        g.fill(left - 2, top - 2, left + W + 2, top + H + 2, 0xFF5B3A1E);
        g.fill(left, top, left + W / 2, top + H, 0xFFE9DCB6);
        g.fill(left + W / 2, top, left + W, top + H, 0xFFEFE3BF);
        g.fill(left + W / 2 - 2, top, left + W / 2 + 2, top + H, 0xFFB89B64);
        g.fill(left + W / 2 - 6, top, left + W / 2 - 2, top + H, 0x22000000);
        g.fill(left + W / 2 + 2, top, left + W / 2 + 6, top + H, 0x14000000);
        g.drawCenteredString(this.font, Component.translatable("item.wolfwalkers.moon_book"), left + W / 4, top + 5, 0x6B4A22);

        // left page: the illustration (smaller if the page also shows a recipe), and the recipe
        Page p = PAGES[page];
        int size = p.recipe() != null ? 64 : 112;
        int ix = left + (W / 2 - size) / 2, iy = top + 16;
        g.fill(ix - 3, iy - 3, ix + size + 3, iy + size + 3, 0xFF3A2814);
        g.fill(ix - 1, iy - 1, ix + size + 1, iy + size + 1, 0xFFC9A96A);
        g.blit(new ResourceLocation("wolfwalkers", "textures/gui/book/" + p.art() + ".png"), ix, iy, size, size, 0, 0, 64, 64, 64, 64);
        if (p.recipe() != null) drawRecipe(g, p.recipe(), left + (W / 2 - 128) / 2 - 3, top + 98, mouseX, mouseY);

        // right page: the text
        List<FormattedCharSequence> lines = this.font.split(Component.translatable("book.wolfwalkers.moon." + (page + 1)), W / 2 - 34);
        for (int i = 0; i < Math.min(lines.size(), MAX_LINES); i++) {
            g.drawString(this.font, lines.get(i), left + W / 2 + 16, top + 14 + i * 9, 0x2A1A0A, false);
        }
        g.drawCenteredString(this.font, Component.literal((page + 1) + " / " + PAGE_COUNT), left + W * 3 / 4, top + H - 22, 0x7A5A32);
        super.render(g, mouseX, mouseY, partial);
        if (!hovered.isEmpty()) g.renderTooltip(this.font, hovered, mouseX, mouseY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
