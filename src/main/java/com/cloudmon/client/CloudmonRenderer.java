package com.cloudmon.client;

import com.cloudmon.CloudmonEntity;
import com.cloudmon.CloudmonMod;
import com.cloudmon.Species;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.util.Identifier;

public class CloudmonRenderer extends MobEntityRenderer<CloudmonEntity, CloudmonRenderState, CloudmonModel> {
    private static final Identifier TEXTURE = Identifier.of(CloudmonMod.ID, "textures/entity/palette.png");

    public CloudmonRenderer(EntityRendererFactory.Context ctx, ModelPart root, Species species) {
        super(ctx, new CloudmonModel(root, species), 0.4f);
    }

    @Override
    public CloudmonRenderState createRenderState() {
        return new CloudmonRenderState();
    }

    @Override
    public void updateRenderState(CloudmonEntity entity, CloudmonRenderState state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.stones = entity.getStones();
    }

    @Override
    public Identifier getTexture(CloudmonRenderState state) {
        return TEXTURE;
    }
}
