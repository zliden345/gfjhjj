package com.junglepatron.client;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.util.math.MathHelper;

/** Змей: поднятая шея с головой и капюшоном и длинный извивающийся хвост. */
public class PatronModel extends EntityModel<LivingEntityRenderState> {
    private static final int TAIL = 6, NECK = 4;
    private final ModelPart[] tail = new ModelPart[TAIL], neck = new ModelPart[NECK];
    private final ModelPart head, tongue;

    public PatronModel(ModelPart root) {
        super(root);
        ModelPart part = root;
        for (int i = 0; i < TAIL; i++) part = tail[i] = part.getChild("tail" + i);
        part = root;
        for (int i = 0; i < NECK; i++) part = neck[i] = part.getChild("neck" + i);
        head = part.getChild("head");
        tongue = head.getChild("tongue");
    }

    public static TexturedModelData create() {
        ModelData data = new ModelData();
        ModelPartData part = data.getRoot();
        for (int i = 0; i < TAIL; i++) {
            int w = 11 - i, h = Math.max(3, 9 - i);
            part = part.addChild("tail" + i, ModelPartBuilder.create().uv(0, 0)
                    .cuboid(-w / 2f, 4 - h, 0, w, h, 10),
                i == 0 ? ModelTransform.pivot(0, 20, 2) : ModelTransform.pivot(0, 0, 9));
        }
        part = data.getRoot();
        for (int i = 0; i < NECK; i++) {
            part = part.addChild("neck" + i, ModelPartBuilder.create().uv(0, 32)
                    .cuboid(-5, -9, -4, 10, 10, 8)
                    .uv(64, 32).cuboid(-3, -9, -4.5f, 6, 9, 1),
                i == 0 ? ModelTransform.pivot(0, 23, 1) : ModelTransform.pivot(0, -8, 0));
        }
        ModelPartData head = part.addChild("head", ModelPartBuilder.create()
                .uv(0, 56).cuboid(-6, -7, -11, 12, 6, 14)
                .uv(0, 80).cuboid(-5, -1, -10, 10, 2, 11)
                .uv(56, 80).cuboid(-11, -10, 0, 22, 14, 2)
                .uv(0, 112).cuboid(-6.2f, -6, -8, 1, 2, 3)
                .uv(0, 112).cuboid(5.2f, -6, -8, 1, 2, 3)
                .uv(64, 56).cuboid(-4, -1, -10.5f, 1, 3, 1)
                .uv(64, 56).cuboid(3, -1, -10.5f, 1, 3, 1),
            ModelTransform.pivot(0, -9, 0));
        head.addChild("tongue", ModelPartBuilder.create().uv(32, 112).cuboid(-1, 0, -6, 2, 0, 6),
            ModelTransform.pivot(0, -1, -11));
        return TexturedModelData.of(data, 128, 128);
    }

    @Override
    public void setAngles(LivingEntityRenderState state) {
        super.setAngles(state);
        float t = state.age * 0.12f;
        for (int i = 0; i < TAIL; i++) tail[i].yaw = MathHelper.sin(t - i * 0.9f) * 0.35f;
        for (int i = 0; i < NECK; i++) {
            neck[i].roll = MathHelper.sin(t * 0.7f + i * 0.8f) * 0.07f;
            neck[i].pitch = i == 0 ? -0.15f : i == NECK - 1 ? 0.2f : 0.05f;
        }
        head.pitch = -0.1f + MathHelper.sin(t * 0.5f) * 0.08f;
        head.yaw = MathHelper.sin(t * 0.4f) * 0.2f;
        tongue.visible = state.age % 40 < 12;
    }
}
