package com.example.wolfwalkers.client;

import com.example.wolfwalkers.item.WolfArmorItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.armortrim.ArmorTrim;

import java.util.Optional;

/**
 * Draws the armor in the wolf's chest slot: the wolf's own (already posed) model, a little bigger, with the armor texture.
 * Reusing the posed model keeps sitting, walking, head tilt and the tail in step with the wolf for free.
 * It is scaled around the feet so the wolf does not sink into the ground.
 */
public class WolfArmorLayer extends RenderLayer<Wolf, WolfModel<Wolf>> {
    private static final float GROW = 1.08F;
    /** The trim is drawn a hair above the armor so the two never fight for the same pixels. */
    private static final float GROW_TRIM = 1.086F;
    /** In model space the feet are at 24 pixels = 1.5 blocks below the model origin. */
    private static final double FEET = 1.5D;

    public WolfArmorLayer(RenderLayerParent<Wolf, WolfModel<Wolf>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, Wolf wolf,
                       float limbSwing, float limbSwingAmount, float partialTick,
                       float ageInTicks, float netHeadYaw, float headPitch) {
        ItemStack stack = wolf.getItemBySlot(EquipmentSlot.CHEST);
        if (!(stack.getItem() instanceof WolfArmorItem armor) || wolf.isInvisible()) return;

        float r = 1.0F, g = 1.0F, b = 1.0F;
        if (stack.getItem() instanceof DyeableLeatherItem dyeable) {
            int color = dyeable.getColor(stack);
            r = (color >> 16 & 255) / 255.0F;
            g = (color >> 8 & 255) / 255.0F;
            b = (color & 255) / 255.0F;
        }

        poseStack.pushPose();
        poseStack.translate(0.0D, FEET, 0.0D);
        poseStack.scale(GROW, GROW, GROW);
        poseStack.translate(0.0D, -FEET, 0.0D);
        // the same foil buffer vanilla armor uses, so enchanted wolf armor glows on the wolf too
        VertexConsumer base = ItemRenderer.getArmorFoilBuffer(buffer, RenderType.entityCutoutNoCull(armor.tier().texture()), false, stack.hasFoil());
        this.getParentModel().renderToBuffer(poseStack, base, light, LivingEntityRenderer.getOverlayCoords(wolf, 0.0F), r, g, b, 1.0F);
        if (armor.tier().dyeable()) {
            renderColoredCutoutModel(this.getParentModel(), armor.tier().overlay(), poseStack, buffer, light, wolf, 1.0F, 1.0F, 1.0F);
        }
        poseStack.popPose();

        Optional<ArmorTrim> trim = ArmorTrim.getTrim(wolf.level().registryAccess(), stack);
        if (trim.isPresent()) {
            ArmorTrim t = trim.get();
            int rgb = WolfTrims.color(t.material().value().assetName(), armor.tier());
            poseStack.pushPose();
            poseStack.translate(0.0D, FEET, 0.0D);
            poseStack.scale(GROW_TRIM, GROW_TRIM, GROW_TRIM);
            poseStack.translate(0.0D, -FEET, 0.0D);
            renderColoredCutoutModel(this.getParentModel(), WolfTrims.texture(t.pattern().value().assetId()), poseStack, buffer,
                    light, wolf, (rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F);
            poseStack.popPose();
        }
    }
}
