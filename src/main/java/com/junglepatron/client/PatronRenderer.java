package com.junglepatron.client;

import com.junglepatron.JungleMod;
import com.junglepatron.PatronEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public class PatronRenderer extends MobEntityRenderer<PatronEntity, LivingEntityRenderState, PatronModel> {
    private static final Identifier TEXTURE = JungleMod.id("textures/entity/jungle_patron.png");

    public PatronRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new PatronModel(ctx.getPart(JungleClient.PATRON)), 1.4f);
    }

    @Override
    public LivingEntityRenderState createRenderState() { return new LivingEntityRenderState(); }

    @Override
    protected void scale(LivingEntityRenderState state, MatrixStack matrices) { matrices.scale(1.6f, 1.6f, 1.6f); }

    @Override
    public Identifier getTexture(LivingEntityRenderState state) { return TEXTURE; }
}
