package com.example.wolfwalkers.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;

/** Opens the guide with the normal book reader; the pages are language keys book.wolfwalkers.moon.1 ... */
public class MoonBookScreen {
    public static final int PAGES = 11;

    public static void open() {
        Minecraft.getInstance().setScreen(new BookViewScreen(new BookViewScreen.BookAccess() {
            @Override
            public int getPageCount() {
                return PAGES;
            }

            @Override
            public FormattedText getPageRaw(int index) {
                return Component.translatable("book.wolfwalkers.moon." + (index + 1));
            }
        }));
    }
}
