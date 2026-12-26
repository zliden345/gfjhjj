package com.junglepatron.client;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.util.math.MathHelper;

public class HopperModel extends EntityModel<LivingEntityRenderState> {
    private final ModelPart head, leftEar, rightEar, leftLeg, rightLeg;

    public HopperModel(ModelPart root) {
        super(root);
        head = root.getChild("head");
        leftEar = head.getChild("left_ear");
        rightEar = head.getChild("right_ear");
        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");
    }

    public static TexturedModelData create() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        root.addChild("body", ModelPartBuilder.create().uv(0, 0).cuboid(-4, -5, -5, 8, 9, 10),
            ModelTransform.pivot(0, 16, 1));
        ModelPartData head = root.addChild("head", ModelPartBuilder.create().uv(0, 20).cuboid(-4, -7, -5, 8, 7, 7),
            ModelTransform.pivot(0, 12, -3));
        head.addChild("left_ear", ModelPartBuilder.create().uv(32, 20).cuboid(-1.5f, -9, -0.5f, 3, 9, 1),
            ModelTransform.pivot(2, -7, 0));
        head.addChild("right_ear", ModelPartBuilder.create().uv(32, 20).cuboid(-1.5f, -9, -0.5f, 3, 9, 1),
            ModelTransform.pivot(-2, -7, 0));
        for (int side : new int[] {-1, 1}) {
            root.addChild(side < 0 ? "right_leg" : "left_leg",
                ModelPartBuilder.create().uv(0, 36).cuboid(-1.5f, 0, -5, 3, 6, 7), ModelTransform.pivot(side * 4, 18, 3));
            root.addChild(side < 0 ? "right_arm" : "left_arm",
                ModelPartBuilder.create().uv(24, 36).cuboid(-1, 0, -1.5f, 2, 6, 3), ModelTransform.pivot(side * 2.5f, 18, -4));
        }
        root.addChild("tail", ModelPartBuilder.create().uv(40, 0).cuboid(-2, -2, 0, 4, 4, 3),
            ModelTransform.pivot(0, 16, 6));
        return TexturedModelData.of(data, 64, 64);
    }

    @Override
    public void setAngles(LivingEntityRenderState state) {
        super.setAngles(state);
        float wiggle = MathHelper.sin(state.age * 0.2f) * 0.1f;
        leftEar.roll = 0.15f + wiggle;
        rightEar.roll = -0.15f - wiggle;
        head.pitch = wiggle * 0.5f;
        float kick = MathHelper.sin(state.age * 0.5f) * 0.5f;
        leftLeg.pitch = kick;
        rightLeg.pitch = kick;
    }
}
