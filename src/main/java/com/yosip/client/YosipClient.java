package com.yosip.client;

import com.yosip.client.account.Accounts;
import com.yosip.client.module.render.Crosshair;
import com.yosip.client.ui.MainMenuScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import com.yosip.client.core.ConfigManager;
import com.yosip.client.core.ModuleManager;
import com.yosip.client.hud.HudManager;
import com.yosip.client.module.misc.ClientSettings;
import com.yosip.client.module.misc.DiscordRPC;
import com.yosip.client.module.misc.ModuleList;
import com.yosip.client.module.misc.Notifications;
import com.yosip.client.module.render.FullBright;
import com.yosip.client.render.WorldOverlay;
import com.yosip.client.ui.ClickGuiScreen;
import com.yosip.client.util.Inventory;
import com.yosip.client.util.Rotations;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class YosipClient implements ClientModInitializer {
    public static final String NAME = "Yosip Client";
    public static final String VERSION = "1.1.0";

    private static boolean loaded;

    @Override
    public void onInitializeClient() {
        ModuleManager.init();
        HudManager.init();
        // The config needs the game options, so it is read once the client has started.
        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
            ModuleManager.get(ModuleList.class).setEnabled(true);
            ModuleManager.get(Notifications.class).setEnabled(true);
            ConfigManager.loadStartup();
            Accounts.load();
            ModuleManager.get(Notifications.class).apply();
            loaded = true;
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            ConfigManager.save();
            ModuleManager.get(FullBright.class).restore();
            ModuleManager.get(DiscordRPC.class).setEnabled(false);
        });
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            Inventory.tick();
            Rotations.tick();
            ModuleManager.tick(mc);
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            // The title screen is swapped here because the game creates it in several places.
            if (loaded && mc.getOverlay() == null && mc.currentScreen != null && mc.currentScreen.getClass() == TitleScreen.class
                    && ModuleManager.get(ClientSettings.class).mainMenu.get()) {
                mc.setScreen(new MainMenuScreen());
            }
        });
        HudLayerRegistrationCallback.EVENT.register(layers -> layers.replaceLayer(IdentifiedLayer.CROSSHAIR,
                vanilla -> IdentifiedLayer.of(IdentifiedLayer.CROSSHAIR, (ctx, counter) -> {
                    Crosshair crosshair = ModuleManager.get(Crosshair.class);
                    if (!crosshair.isEnabled() || !MinecraftClient.getInstance().options.getPerspective().isFirstPerson()) {
                        vanilla.render(ctx, counter);
                    } else if (!MinecraftClient.getInstance().options.hudHidden) {
                        crosshair.draw(ctx);
                    }
                })));
        WorldRenderEvents.LAST.register(WorldOverlay::render);
        HudLayerRegistrationCallback.EVENT.register(layers -> layers.attachLayerAfter(
                IdentifiedLayer.MISC_OVERLAYS, Identifier.of("yosip", "hud"), HudManager::render));
    }

    public static void onKey(long window, int key, int action) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!loaded || action != GLFW.GLFW_PRESS || key == GLFW.GLFW_KEY_UNKNOWN
                || window != mc.getWindow().getHandle() || mc.currentScreen != null || mc.player == null) return;
        if (key == ModuleManager.get(ClientSettings.class).getKey()) {
            // Opened on the next run of the task queue so this key press does not close it again.
            mc.send(() -> mc.setScreen(new ClickGuiScreen()));
            return;
        }
        ModuleManager.onKey(key);
    }
}
