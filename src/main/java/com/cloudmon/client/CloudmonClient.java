package com.cloudmon.client;

import com.cloudmon.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class CloudmonClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        for (Species s : Species.values()) {
            EntityModelLayer layer = new EntityModelLayer(Identifier.of(CloudmonMod.ID, s.id), "main");
            EntityModelLayerRegistry.registerModelLayer(layer, () -> CloudmonModel.create(s));
            EntityRendererRegistry.register(CloudmonMod.TYPES.get(s),
                ctx -> new CloudmonRenderer(ctx, ctx.getPart(layer), s));
        }
        EntityRendererRegistry.register(CloudmonMod.BALL_TYPE, FlyingItemEntityRenderer::new);

        EntityRendererRegistry.register(CloudmonMod.TRAINER, TrainerRenderer::new);

        KeyBinding pedia = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.cloudmon.pedia", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, "category.cloudmon"));
        KeyBinding previous = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.cloudmon.previous", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UP, "category.cloudmon"));
        KeyBinding next = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.cloudmon.next", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_DOWN, "category.cloudmon"));
        KeyBinding summon = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.cloudmon.summon", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "category.cloudmon"));
        KeyBinding menu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.cloudmon.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.cloudmon"));
        KeyBinding hud = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.cloudmon.hud", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "category.cloudmon"));
        HudRenderCallback.EVENT.register((ctx, counter) -> TeamHud.render(ctx));
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof InventoryScreen || screen instanceof CreativeInventoryScreen)
                ScreenEvents.afterRender(screen).register((current, ctx, mouseX, mouseY, delta) ->
                    TeamHud.renderBesideInventory(ctx, (HandledScreen<?>) current, mouseX, mouseY));
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (hud.wasPressed()) TeamHud.visible = !TeamHud.visible;
            while (summon.wasPressed()) ClientPlayNetworking.send(new Net.Action("summon", 0));
            while (previous.wasPressed()) ClientPlayNetworking.send(new Net.Action("cycle", 0));
            while (next.wasPressed()) ClientPlayNetworking.send(new Net.Action("cycle", 1));
            while (pedia.wasPressed()) ClientPlayNetworking.send(new Net.Action("pedia", 0));
            while (menu.wasPressed()) ClientPlayNetworking.send(new Net.Action("menu", 0));
        });

        ClientPlayNetworking.registerGlobalReceiver(Net.State.ID, (payload, context) -> {
            var data = payload.data();
            switch (data.getString("screen")) {
                case "hud" -> TeamHud.team = TeamState.read((net.minecraft.nbt.NbtList) data.get("team"));
                case "battle" -> context.client().setScreen(new BattleScreen(data));
                case "learn" -> context.client().setScreen(new LearnScreen(data));
                case "pc" -> context.client().setScreen(new PcScreen(data));
                case "stats" -> context.client().setScreen(new StatsScreen(data));
                case "pedia" -> context.client().setScreen(new PediaScreen(data));
                case "arena" -> context.client().setScreen(new ArenaScreen(data));
                case "close" -> context.client().setScreen(null);
                default -> context.client().setScreen(new TeamScreen(data));
            }
        });
    }
}
