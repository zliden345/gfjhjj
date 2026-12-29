package com.yosip.client.hud;

import com.yosip.client.render.NameTagRenderer;
import com.yosip.client.ui.HudEditorScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class HudManager {
    private static final List<HudElement> ELEMENTS = new ArrayList<>();
    private static final MinecraftClient MC = MinecraftClient.getInstance();

    private HudManager() {}

    public static List<HudElement> elements() { return ELEMENTS; }

    public static void init() {
        ELEMENTS.add(new Widgets.Watermark());
        ELEMENTS.add(new TextElement("FPS", 0f, 0.09f, () -> String.valueOf(MC.getCurrentFps())));
        ELEMENTS.add(new TextElement("CPS", 0f, 0.145f, () -> Cps.left() + " | " + Cps.right()));
        ELEMENTS.add(new TextElement("XYZ", 0f, 0.20f, () -> MC.player == null ? "-" :
                String.format(Locale.ROOT, "%.1f  %.1f  %.1f", MC.player.getX(), MC.player.getY(), MC.player.getZ())));
        ELEMENTS.add(new TextElement("BPS", 0f, 0.255f, () -> {
            if (MC.player == null) return "0.00";
            Vec3d moved = MC.player.getPos().subtract(MC.player.prevX, MC.player.prevY, MC.player.prevZ);
            return String.format(Locale.ROOT, "%.2f", Math.hypot(moved.x, moved.z) * 20);
        }));
        ELEMENTS.add(new TextElement("DIR", 0f, 0.31f, HudManager::direction));
        ELEMENTS.add(new Widgets.Modules());
        ELEMENTS.add(new Widgets.Armor());
        ELEMENTS.add(new Widgets.Potions());
        ELEMENTS.add(new Widgets.Toasts());
        ELEMENTS.add(new Widgets.Target());
    }

    private static String direction() {
        if (MC.player == null) return "-";
        return switch (MC.player.getHorizontalFacing()) {
            case NORTH -> "Север  -Z";
            case SOUTH -> "Юг  +Z";
            case WEST -> "Запад  -X";
            default -> "Восток  +X";
        };
    }

    public static void render(DrawContext ctx, RenderTickCounter counter) {
        if (MC.player == null || MC.options.hudHidden || MC.getDebugHud().shouldShowDebugHud()) return;
        NameTagRenderer.render(ctx, counter.getTickDelta(false));
        if (MC.currentScreen instanceof HudEditorScreen) return;
        for (HudElement e : ELEMENTS) {
            if (e.visible) e.render(ctx, false);
        }
    }
}
