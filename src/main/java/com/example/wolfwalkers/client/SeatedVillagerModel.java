package com.example.wolfwalkers.client;

import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** El modelo de aldeano de siempre, con las piernas dobladas hacia delante cuando está sentado. */
public class SeatedVillagerModel<T extends Entity> extends VillagerModel<T> {
    /** Cuánto baja el cuerpo al sentarse, en bloques. */
    public static final float DROP = 0.586F;
    private final ModelPart right, left;

    public SeatedVillagerModel(ModelPart root) {
        super(root);
        this.right = root.getChild("right_leg");
        this.left = root.getChild("left_leg");
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, age, headYaw, headPitch);
        float p = ClientSeats.progress(entity, age);
        if (p <= 0.0F) return;
        right.xRot = Mth.lerp(p, right.xRot, -1.4137F);
        left.xRot = Mth.lerp(p, left.xRot, -1.4137F);
        right.yRot = 0.314F * p;
        left.yRot = -0.314F * p;
    }
}
