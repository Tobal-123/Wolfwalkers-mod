package com.example.wolfwalkers.client;

import net.minecraft.client.model.WolfModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Wolf;

/**
 * The vanilla wolf model plus a sleeping pose: belly on the ground, front paws stretched out with the chin over them,
 * hind legs at the sides, tail curled, slow breathing and a small ear twitch now and then.
 * Positions are in model pixels: y grows downwards, the ground is y = 24 and the wolf looks towards -z.
 */
public class SleepingWolfModel extends WolfModel<Wolf> {
    private final ModelPart head, realHead, body, upperBody, rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg, tail;
    private final ModelPart[] parts;
    private float sleep, time;

    public SleepingWolfModel(ModelPart root) {
        super(root);
        this.head = root.getChild("head");
        this.realHead = this.head.getChild("real_head");
        this.body = root.getChild("body");
        this.upperBody = root.getChild("upper_body");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.tail = root.getChild("tail");
        this.parts = new ModelPart[]{head, body, upperBody, rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg, tail};
    }

    @Override
    public void prepareMobModel(Wolf wolf, float limbSwing, float limbSwingAmount, float partialTick) {
        // one model is shared by every wolf: undo the last sleeper's pose first
        for (ModelPart part : parts) {
            part.resetPose();
            part.xScale = part.yScale = part.zScale = 1.0F;
        }
        super.prepareMobModel(wolf, limbSwing, limbSwingAmount, partialTick);
        this.sleep = ClientWolfSleep.amount(wolf, partialTick);
        this.time = wolf.tickCount + partialTick + wolf.getId() * 17;     // so a pack does not breathe in unison
    }

    @Override
    public void setupAnim(Wolf wolf, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        super.setupAnim(wolf, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        if (sleep <= 0.0F) return;
        float breath = Mth.sin(time * 0.08F);                              // one breath every 4 seconds
        float flat = -Mth.HALF_PI;

        pose(body, 0.0F, 21.0F, 2.0F, Mth.HALF_PI, 0.0F);
        pose(upperBody, -1.0F, 21.0F, -3.0F, Mth.HALF_PI, 0.0F);
        pose(head, -1.0F, 19.0F + breath * 0.25F, -7.0F, 0.08F, 0.3F);
        pose(rightFrontLeg, -2.5F, 23.0F, -4.0F, flat, 0.0F);
        pose(leftFrontLeg, 0.5F, 23.0F, -4.0F, flat, 0.0F);
        pose(rightHindLeg, -5.0F, 23.0F, 8.0F, flat, 0.0F);
        pose(leftHindLeg, 3.0F, 23.0F, 8.0F, flat, 0.0F);
        pose(tail, -1.0F, 23.0F, 9.0F, Mth.HALF_PI, 1.75F);

        // the chest and belly rise and fall (local z is up after the body's rotation)
        float swell = breath * sleep;
        upperBody.zScale = 1.0F + 0.06F * swell;
        upperBody.xScale = 1.0F + 0.03F * swell;
        body.zScale = 1.0F + 0.04F * swell;

        float cycle = time % 140.0F;                                       // an ear twitch every 7 seconds
        if (cycle < 8.0F) realHead.zRot += Mth.sin(cycle * Mth.PI / 4.0F) * 0.08F * sleep;
    }

    private void pose(ModelPart part, float x, float y, float z, float xRot, float yRot) {
        part.x = Mth.lerp(sleep, part.x, x);
        part.y = Mth.lerp(sleep, part.y, y);
        part.z = Mth.lerp(sleep, part.z, z);
        part.xRot = Mth.lerp(sleep, part.xRot, xRot);
        part.yRot = Mth.lerp(sleep, part.yRot, yRot);
        part.zRot = Mth.lerp(sleep, part.zRot, 0.0F);
    }
}
