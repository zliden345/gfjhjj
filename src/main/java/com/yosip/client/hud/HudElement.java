package com.yosip.client.hud;

import net.minecraft.client.gui.DrawContext;

/** Position is a fraction of the free screen space, so it survives resolution changes. */
public abstract class HudElement {
    public final String name;
    public float x, y;
    public boolean visible = true;
    public int width = 40, height = 14;
    private final float defaultX, defaultY;

    protected HudElement(String name, float x, float y) {
        this.name = name;
        this.x = defaultX = x;
        this.y = defaultY = y;
    }

    public void reset() {
        x = defaultX;
        y = defaultY;
        visible = true;
    }

    public int left(int screenWidth) { return 4 + Math.round(x * Math.max(0, screenWidth - width - 8)); }
    public int top(int screenHeight) { return 4 + Math.round(y * Math.max(0, screenHeight - height - 8)); }

    public void move(int left, int top, int screenWidth, int screenHeight) {
        x = clamp((left - 4f) / Math.max(1, screenWidth - width - 8));
        y = clamp((top - 4f) / Math.max(1, screenHeight - height - 8));
    }

    private static float clamp(float v) { return Math.max(0, Math.min(1, v)); }

    /**
     * Draws at the current position and updates the size.
     * @param preview true in the HUD editor, where empty elements show sample content
     */
    public abstract void render(DrawContext ctx, boolean preview);
}
