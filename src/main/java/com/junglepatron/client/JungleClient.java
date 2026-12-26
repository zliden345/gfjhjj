package com.junglepatron.client;

import com.junglepatron.JungleMod;
import com.junglepatron.ThrowPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayer;

public class JungleClient implements ClientModInitializer {
    public static final EntityModelLayer PATRON = new EntityModelLayer(JungleMod.id("jungle_patron"), "main");

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(PATRON, PatronModel::create);
        EntityRendererRegistry.register(JungleMod.PATRON, PatronRenderer::new);
        EntityRendererRegistry.register(JungleMod.VENOM, FlyingItemEntityRenderer::new);
        EntityRendererRegistry.register(JungleMod.BLADE_ENTITY, ctx -> new FlyingItemEntityRenderer<>(ctx, 1.6f, true));
        SunClient.register();
        BlockRenderLayerMap.INSTANCE.putBlock(JungleMod.ALTAR, RenderLayer.getCutout());

        // ЛКМ с клинком в руке метает его вместо удара и ломания блоков.
        ClientPreAttackCallback.EVENT.register((client, player, clicks) -> {
            if (player.isSpectator() || !player.getMainHandStack().isOf(JungleMod.BLADE)) return false;
            if (clicks > 0) ClientPlayNetworking.send(new ThrowPayload());
            return true;
        });
    }
}
