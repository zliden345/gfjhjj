package com.yosip.client.ui;

import com.yosip.client.core.ConfigManager;
import com.yosip.client.hud.HudElement;
import com.yosip.client.hud.HudManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Drag HUD elements with the left button, hide or show them with the right one. */
public class HudEditorScreen extends Screen {
    private HudElement dragging;
    private int offsetX, offsetY;

    public HudEditorScreen() {
        super(Text.literal("HUD editor"));
    }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        ctx.fill(0, 0, width, height, 0x60000000);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        for (HudElement e : HudManager.elements()) {
            int x = e.left(width), y = e.top(height);
            Draw.rect(ctx, x - 2, y - 2, e.width + 4, e.height + 4, 4,
                    Theme.argb(e.visible ? Theme.accent() : 0xEF4444, e == dragging ? 0.45f : 0.22f));
            e.render(ctx, true);
            if (!e.visible) {
                Draw.rect(ctx, x, y, e.width, e.height, 3, 0xB0200A0A);
                Draw.text(ctx, "скрыто", x + 4, y + 3, 0xFFF87171);
            }
        }
        String help = "ЛКМ — перетащить · ПКМ — скрыть или показать · R — сбросить · Esc — назад";
        int w = Draw.width(help);
        Draw.rect(ctx, (width - w) / 2f - 8, height / 2f - 8, w + 16, 17, 6, Theme.argb(Theme.BACKGROUND, 0.9f));
        Draw.text(ctx, help, (width - w) / 2f, height / 2f - 3, Theme.argb(Theme.TEXT, 1));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (HudElement e : HudManager.elements().reversed()) {
            int x = e.left(width), y = e.top(height);
            if (mx < x || my < y || mx > x + e.width || my > y + e.height) continue;
            if (button == 1) {
                e.visible = !e.visible;
            } else {
                dragging = e;
                offsetX = (int) mx - x;
                offsetY = (int) my - y;
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging == null) return false;
        dragging.move((int) mx - offsetX, (int) my - offsetY, width, height);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = null;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_R) {
            HudManager.elements().forEach(HudElement::reset);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void close() {
        client.setScreen(new ClickGuiScreen());
    }

    @Override
    public void removed() {
        ConfigManager.save();
    }
}
