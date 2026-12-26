package com.junglepatron.client;

import com.junglepatron.JungleMod;
import com.junglepatron.sun.Accessories;
import com.junglepatron.sun.Sun;
import com.junglepatron.sun.SunPackets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import java.util.HashMap;
import java.util.Map;

public final class SunClient {
    private static boolean heat;
    private static final Map<Integer, Integer> WORN = new HashMap<>();
    private static final EntityModelLayer BIPED = new EntityModelLayer(JungleMod.id("sun_biped"), "main");
    private static final EntityModelLayer WEAR = new EntityModelLayer(JungleMod.id("accessory"), "main");
    private static final EntityModelLayer HOPPER = new EntityModelLayer(JungleMod.id("sun_hopper"), "main");

    public static boolean hot(ClientWorld world) {
        return heat && world.getRegistryKey() == World.OVERWORLD;
    }

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(SunPackets.Heat.ID, (payload, context) -> heat = payload.active());
        ClientPlayNetworking.registerGlobalReceiver(SunPackets.Worn.ID,
            (payload, context) -> WORN.put(payload.entity(), payload.mask()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            heat = false;
            WORN.clear();
            Accessories.hidden = false;
        });

        EntityModelLayerRegistry.registerModelLayer(BIPED,
            () -> TexturedModelData.of(BipedEntityModel.getModelData(Dilation.NONE, 0f), 64, 64));
        EntityModelLayerRegistry.registerModelLayer(WEAR,
            () -> TexturedModelData.of(BipedEntityModel.getModelData(new Dilation(1.1f), 0f), 64, 64));
        EntityModelLayerRegistry.registerModelLayer(HOPPER, HopperModel::create);
        EntityRendererRegistry.register(Sun.GHOUL, ctx -> new Humanoid<>(ctx, "sun_ghoul"));
        EntityRendererRegistry.register(Sun.KNIGHT, ctx -> new Humanoid<>(ctx, "sun_knight"));
        EntityRendererRegistry.register(Sun.HOPPER, HopperRenderer::new);
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof PlayerEntityRenderer player)
                helper.register(new Worn(player, new BipedEntityModel<>(ctx.getPart(WEAR))));
        });
    }

    private static class Humanoid<T extends MobEntity>
            extends BipedEntityRenderer<T, BipedEntityRenderState, BipedEntityModel<BipedEntityRenderState>> {
        private final Identifier texture;

        Humanoid(EntityRendererFactory.Context ctx, String name) {
            super(ctx, new BipedEntityModel<>(ctx.getPart(BIPED)), 0.5f);
            texture = JungleMod.id("textures/entity/" + name + ".png");
        }

        @Override
        public BipedEntityRenderState createRenderState() { return new BipedEntityRenderState(); }

        @Override
        public Identifier getTexture(BipedEntityRenderState state) { return texture; }
    }

    private static class HopperRenderer extends MobEntityRenderer<com.junglepatron.sun.SunHopperEntity, LivingEntityRenderState, HopperModel> {
        private static final Identifier TEXTURE = JungleMod.id("textures/entity/sun_hopper.png");

        HopperRenderer(EntityRendererFactory.Context ctx) { super(ctx, new HopperModel(ctx.getPart(HOPPER)), 0.4f); }

        @Override
        public LivingEntityRenderState createRenderState() { return new LivingEntityRenderState(); }

        @Override
        public Identifier getTexture(LivingEntityRenderState state) { return TEXTURE; }
    }

    /** Рисует аксессуары поверх игрока и его брони. */
    private static class Worn extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
        private final BipedEntityModel<PlayerEntityRenderState> model;

        Worn(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context,
             BipedEntityModel<PlayerEntityRenderState> model) {
            super(context);
            this.model = model;
        }

        @Override
        public void render(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                           PlayerEntityRenderState state, float yaw, float pitch) {
            int mask = WORN.getOrDefault(state.id, 0);
            if (mask == 0 || state.invisible) return;
            model.setAngles(state);
            if ((mask & 1) != 0) draw(matrices, consumers, light, "solar_amulet");
            if ((mask & 2) != 0) draw(matrices, consumers, light, "hopper_charm");
        }

        private void draw(MatrixStack matrices, VertexConsumerProvider consumers, int light, String name) {
            model.render(matrices, consumers.getBuffer(RenderLayer.getArmorCutoutNoCull(
                JungleMod.id("textures/entity/accessory/" + name + ".png"))), light, OverlayTexture.DEFAULT_UV);
        }
    }
}
