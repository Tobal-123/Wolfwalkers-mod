package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.WildWolf;
import com.example.wolfwalkers.entity.WolfCoat;
import com.example.wolfwalkers.entity.WolfEyes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.LightLayer;

/**
 * Ojos de los lobos (los del mod y los vanilla).
 * Con un color elegido: brillan siempre. Con ojos naturales: de día solo se ve la textura; en la oscuridad
 * reflejan la luz con el color del iris de su pelaje (rojo si el lobo está furioso).
 */
public class WolfEyesLayer extends RenderLayer<Wolf, WolfModel<Wolf>> {
    private static final ResourceLocation EYES =
            new ResourceLocation(WolfwalkersMod.MODID, "textures/entity/wolf/eyes.png");
    /** El lobo PALE es el del juego: sus ojos ocupan una sola fila de píxeles. */
    private static final ResourceLocation EYES_PALE =
            new ResourceLocation(WolfwalkersMod.MODID, "textures/entity/wolf/eyes_pale.png");

    public WolfEyesLayer(RenderLayerParent<Wolf, WolfModel<Wolf>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, Wolf wolf,
                       float limbSwing, float limbSwingAmount, float partialTick,
                       float ageInTicks, float netHeadYaw, float headPitch) {
        if (wolf.isInvisible() || EasterEggs.wolfSkin(wolf) != null) return;
        if (ClientWolfSleep.amount(wolf, partialTick) > 0.5F) return;     // asleep: the glow goes out

        WolfCoat coat;
        if (wolf instanceof WildWolf wild) {
            coat = WolfCoat.byId(wild.getCoat());
            if (wild.getEyes() > 0) {
                float[] c = WolfEyes.rgb(wild.getEyes());
                renderColoredCutoutModel(this.getParentModel(), coat == WolfCoat.VANILLA_PALE ? EYES_PALE : EYES,
                        poseStack, buffer, LightTexture.FULL_BRIGHT, wolf, c[0], c[1], c[2]);
                return;
            }
        } else if (wolf.getType() == EntityType.WOLF) {
            coat = ClientWolfVariants.coat(wolf);
        } else {
            return;
        }

        float night = darkness(wolf, partialTick);
        if (night <= 0.01F) return;
        int iris = !wolf.isTame() && wolf.isAngry() ? 0xE02A1C : iris(coat);
        float strength = 0.85F * night;
        VertexConsumer out = buffer.getBuffer(RenderType.eyes(coat == WolfCoat.VANILLA_PALE ? EYES_PALE : EYES));
        this.getParentModel().renderToBuffer(poseStack, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                (iris >> 16 & 255) / 255.0F * strength, (iris >> 8 & 255) / 255.0F * strength,
                (iris & 255) / 255.0F * strength, 1.0F);
    }

    /** 0 = hay luz de sobra; 1 = oscuro. Tiene en cuenta antorchas, cuevas y la hora. */
    private static float darkness(Wolf wolf, float partialTick) {
        if (!(wolf.level() instanceof ClientLevel level)) return 0.0F;
        BlockPos pos = BlockPos.containing(wolf.getEyePosition(partialTick));
        float block = level.getBrightness(LightLayer.BLOCK, pos) / 15.0F;
        // getSkyDarken va de 0,2 (noche) a 1 (mediodía)
        float day = Mth.clamp((level.getSkyDarken(partialTick) - 0.2F) / 0.8F, 0.0F, 1.0F);
        float sky = level.getBrightness(LightLayer.SKY, pos) / 15.0F * day;
        return Mth.clamp((0.65F - Math.max(block, sky)) / 0.35F, 0.0F, 1.0F);
    }

    private static int iris(WolfCoat coat) {
        return switch (coat) {
            case SNOWY, BLACK -> 0x6EC8F5;
            case VANILLA_SNOWY -> 0x50A0D2;
            case VANILLA_WOODS -> 0xC48C28;
            case VANILLA_ASHEN -> 0xB08434;
            case VANILLA_CHESTNUT -> 0xA8702C;
            case VANILLA_SPOTTED -> 0xB07A28;
            case VANILLA_STRIPED -> 0xAA7024;
            case RUSSET -> 0xE6C83C;
            case STRIPED -> 0xC88C28;
            default -> 0xE1A52D;
        };
    }
}
