package com.example.wolfwalkers.client;

import com.example.wolfwalkers.entity.WildWolf;
import com.example.wolfwalkers.entity.WolfCoat;
import com.example.wolfwalkers.entity.WolfEyes;
import com.example.wolfwalkers.network.ModNetwork;
import com.example.wolfwalkers.network.SetLookPacket;
import com.example.wolfwalkers.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

/** Pick your wolf-form fur and eye colour. Press K in game. */
public class WolfCustomizeScreen extends Screen {
    private int coat = Math.min(ClientLook.coat, WolfCoat.CUSTOM_COUNT - 1);
    private int eyes = ClientLook.eyes;
    private WildWolf preview;

    public WolfCustomizeScreen() {
        super(Component.translatable("screen.wolfwalkers.customize"));
    }

    @Override
    protected void init() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            preview = new WildWolf(ModEntities.WILD_WOLF.get(), mc.level);
            refreshPreview();
        }
        int cx = this.width / 2;
        int coatY = this.height / 2 + 20;
        int eyesY = coatY + 28;

        addRenderableWidget(Button.builder(Component.literal("<"), b -> { coat = Math.floorMod(coat - 1, WolfCoat.CUSTOM_COUNT); refreshPreview(); })
                .bounds(cx - 110, coatY, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> { coat = Math.floorMod(coat + 1, WolfCoat.CUSTOM_COUNT); refreshPreview(); })
                .bounds(cx + 90, coatY, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal("<"), b -> { eyes = Math.floorMod(eyes - 1, WolfEyes.COUNT); refreshPreview(); })
                .bounds(cx - 110, eyesY, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> { eyes = Math.floorMod(eyes + 1, WolfEyes.COUNT); refreshPreview(); })
                .bounds(cx + 90, eyesY, 20, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("screen.wolfwalkers.apply"), b -> {
            ClientLook.set(coat, eyes);
            ModNetwork.CHANNEL.sendToServer(new SetLookPacket(coat, eyes));
            this.onClose();
        }).bounds(cx - 50, eyesY + 34, 100, 20).build());
    }

    private void refreshPreview() {
        if (preview != null) {
            preview.setCoat(coat);
            preview.setEyes(eyes);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        int cx = this.width / 2;
        int coatY = this.height / 2 + 20;
        int eyesY = coatY + 28;

        g.drawCenteredString(this.font, this.title, cx, 14, 0xFFFFFF);
        if (preview != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, cx, coatY - 14, 55,
                    (float) (cx - mouseX), (float) (coatY - 50 - mouseY), preview);
        }
        g.drawCenteredString(this.font,
                Component.translatable("screen.wolfwalkers.coat").append(": ")
                        .append(Component.translatable("wolfcoat.wolfwalkers." + WolfCoat.byId(coat).id())),
                cx, coatY + 6, 0xFFFFFF);
        g.drawCenteredString(this.font,
                Component.translatable("screen.wolfwalkers.eyes").append(": ")
                        .append(Component.translatable("wolfeyes.wolfwalkers." + WolfEyes.IDS[eyes])),
                cx, eyesY + 6, 0xFFFFFF);
        super.render(g, mouseX, mouseY, partialTick);
    }
}
