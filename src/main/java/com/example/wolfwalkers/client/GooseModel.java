package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.Goose;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Modelo propio del ganso. Las medidas coinciden con la textura que dibuja tools/goose_texture.py. */
public class GooseModel extends HierarchicalModel<Goose> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(WolfwalkersMod.MODID, "goose"), "main");

    private final ModelPart root, neck, head, tail, leftWing, rightWing, leftLeg, rightLeg;

    public GooseModel(ModelPart root) {
        this.root = root;
        this.neck = root.getChild("neck");
        this.head = neck.getChild("head");
        this.tail = root.getChild("tail");
        this.leftWing = root.getChild("left_wing");
        this.rightWing = root.getChild("right_wing");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -3.5F, -5.5F, 7, 7, 11),
                PartPose.offset(0.0F, 16.0F, 0.0F));
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(36, 0)
                .addBox(-1.5F, -8.0F, -1.5F, 3, 9, 3), PartPose.offset(0.0F, 14.0F, -4.5F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(48, 0)
                .addBox(-2.0F, -3.0F, -2.5F, 4, 4, 4), PartPose.offset(0.0F, -8.0F, 0.0F));
        head.addOrReplaceChild("beak", CubeListBuilder.create().texOffs(48, 8).addBox(-1.0F, -1.0F, -5.5F, 2, 2, 3),
                PartPose.ZERO);
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 18).addBox(-2.5F, -1.0F, 0.0F, 5, 3, 3),
                PartPose.offsetAndRotation(0.0F, 13.5F, 5.5F, 0.35F, 0.0F, 0.0F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(34, 18).addBox(0.0F, 0.0F, -4.0F, 1, 5, 9),
                PartPose.offset(3.5F, 13.5F, 0.0F));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(34, 18).mirror().addBox(-1.0F, 0.0F, -4.0F, 1, 5, 9),
                PartPose.offset(-3.5F, 13.5F, 0.0F));
        for (String side : new String[]{"left_leg", "right_leg"}) {
            float x = side.startsWith("left") ? 2.0F : -2.0F;
            PartDefinition leg = root.addOrReplaceChild(side, CubeListBuilder.create().texOffs(0, 32)
                    .addBox(-0.5F, 0.0F, -0.5F, 1, 4, 1), PartPose.offset(x, 20.0F, 1.0F));
            leg.addOrReplaceChild("foot", CubeListBuilder.create().texOffs(4, 32).addBox(-1.5F, 3.0F, -2.5F, 3, 1, 3),
                    PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Goose goose, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        root().getAllParts().forEach(ModelPart::resetPose);
        this.leftLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.2F * limbSwingAmount;
        this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662F + Mth.PI) * 1.2F * limbSwingAmount;
        // cabeceo al andar y mirada
        this.neck.z += Mth.sin(limbSwing * 1.3324F) * 0.8F * Math.min(1.0F, limbSwingAmount);
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.head.xRot = headPitch * Mth.DEG_TO_RAD;

        float time = ageInTicks + goose.getId() * 37;
        boolean still = limbSwingAmount < 0.05F && goose.onGround();
        // picoteo: baja el cuello a pastar de vez en cuando
        float peck = time % 160.0F;
        // amenaza: si alguien se arrima, estira el cuello hacia delante y entreabre las alas
        boolean threatened = still && !goose.isBaby()
                && goose.level().getNearestPlayer(goose, 2.5D) != null;
        float threat = 0.0F;
        if (threatened) {
            threat = 1.0F;
            this.neck.xRot = 1.1F + Mth.sin(time * 0.5F) * 0.08F;
            this.head.xRot -= 0.9F;
        } else if (still && peck < 40.0F) {
            float amount = Mth.sin(peck / 40.0F * Mth.PI);
            this.neck.xRot = amount * 2.3F;
            this.head.xRot -= amount * 0.9F;
        }
        this.tail.yRot = Mth.sin(time * 0.9F) * 0.12F * (time % 300.0F < 40.0F ? 1.0F : 0.0F);
        // aleteo en el aire
        float partial = ageInTicks - goose.tickCount;
        float flap = (Mth.sin(Mth.lerp(partial, goose.oFlap, goose.flap)) + 1.0F)
                * Mth.lerp(partial, goose.oFlapSpeed, goose.flapSpeed);
        this.leftWing.zRot = -flap * 0.7F - threat * 0.6F;
        this.rightWing.zRot = flap * 0.7F + threat * 0.6F;
    }
}
