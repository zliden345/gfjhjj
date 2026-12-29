package com.yosip.client.ui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Shared background and buttons of the client's own out-of-game screens. */
abstract class MenuScreen extends Screen {
    private record Zone(float x, float y, float w, float h, Runnable action) {}

    private final List<Zone> zones = new ArrayList<>();
    private final Map<String, Float> hover = new HashMap<>();
    private long last = System.nanoTime();
    protected float seconds;
    private int mouseX, mouseY;

    protected MenuScreen(String title) { super(Text.literal(title)); }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        ctx.fillGradient(0, 0, width, height, 0xFF0B0B12, Theme.argb(Theme.mix(0x0B0B12, Theme.accent(), 0.22f), 1));
        // Slowly rising dots. Their positions come from the clock, so nothing has to be stored.
        float time = System.currentTimeMillis() % 1_000_000 / 1000f;
        for (int i = 0; i < 60; i++) {
            float seed = i * 0.6180339f % 1f;
            float x = (i * 0.754877f % 1f) * width + (float) Math.sin(time * 0.3f + i) * 8;
            float y = height - ((time * (6 + seed * 14) + seed * height * 3) % (height + 20)) + 10;
            float size = 1 + seed * 2;
            Draw.rect(ctx, x, y, size, size, size / 2, Theme.argb(Theme.accent(), 0.15f + seed * 0.35f));
        }
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        long now = System.nanoTime();
        seconds = (now - last) / 1e9f;
        last = now;
        mouseX = mx;
        mouseY = my;
        super.render(ctx, mx, my, delta);
        zones.clear();
        content(ctx);
    }

    protected abstract void content(DrawContext ctx);

    protected void button(DrawContext ctx, String id, String label, float x, float y, float w, float h, boolean active, Runnable action) {
        boolean over = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        float a = Theme.approach(hover.getOrDefault(id, 0f), over ? 1f : 0f, seconds);
        hover.put(id, a);
        int back = active ? Theme.mix(Theme.CARD, Theme.accent(), 0.45f) : Theme.mix(Theme.CARD, Theme.HOVER, a);
        Draw.rect(ctx, x - a, y, w + 2 * a, h, 6, Theme.argb(back, 0.92f));
        Draw.rect(ctx, x - a, y + h / 2 - 5 * a, 2, 10 * a, 1, Theme.argb(Theme.accent(), a));
        Draw.text(ctx, label, x + (w - Draw.width(label)) / 2f, y + (h - 8) / 2f, Theme.argb(Theme.TEXT, 1));
        zones.add(new Zone(x, y, w, h, action));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = zones.size() - 1; i >= 0; i--) {
            Zone z = zones.get(i);
            if (mx >= z.x() && mx < z.x() + z.w() && my >= z.y() && my < z.y() + z.h()) {
                z.action().run();
                return true;
            }
        }
        return false;
    }
}
