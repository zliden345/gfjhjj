package com.yosip.client.hud;

import com.yosip.client.ui.Draw;
import com.yosip.client.ui.Theme;
import net.minecraft.client.gui.DrawContext;

import java.util.function.Supplier;

/** A "LABEL value" pill. */
public final class TextElement extends HudElement {
    private final Supplier<String> value;

    public TextElement(String name, float x, float y, Supplier<String> value) {
        super(name, x, y);
        this.value = value;
    }

    @Override
    public void render(DrawContext ctx, boolean preview) {
        String text = value.get();
        int label = Draw.boldWidth(name);
        width = label + Draw.width(text) + 15;
        height = 14;
        int px = left(ctx.getScaledWindowWidth()), py = top(ctx.getScaledWindowHeight());
        Draw.rect(ctx, px, py, width, height, 4, Theme.argb(Theme.BACKGROUND, Theme.settings().hudOpacity.f()));
        Draw.bold(ctx, name, px + 5, py + 3, Theme.argb(Theme.accent(), 1));
        Draw.text(ctx, text, px + label + 10, py + 3, Theme.argb(Theme.TEXT, 1));
    }
}
