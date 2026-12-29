package com.yosip.client.module.render;

import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;
import com.yosip.client.ui.Draw;
import net.minecraft.client.gui.DrawContext;

public class Crosshair extends Module {
    private final Setting.Color crossColor = color("Color", 0x22C55E);
    private final Setting.Num size = num("Size", 5, 2, 12, 1);
    private final Setting.Num gap = num("Gap", 2, 0, 8, 1);
    private final Setting.Num thickness = num("Thickness", 1.0, 0.5, 3.0, 0.5);
    private final Setting.Bool dynamic = bool("Dynamic", true);

    public Crosshair() { super("Crosshair", Category.RENDER, "Свой прицел вместо обычного"); }

    public void draw(DrawContext ctx) {
        float cx = ctx.getScaledWindowWidth() / 2f, cy = ctx.getScaledWindowHeight() / 2f;
        float s = size.f(), t = thickness.f(), g = gap.f();
        // The gap opens while the attack is recharging.
        if (dynamic.get() && mc.player != null) g += (1 - mc.player.getAttackCooldownProgress(0)) * 4;
        int c = 0xFF000000 | crossColor.get();
        Draw.rect(ctx, cx - t / 2, cy - g - s, t, s, 0, c);
        Draw.rect(ctx, cx - t / 2, cy + g, t, s, 0, c);
        Draw.rect(ctx, cx - g - s, cy - t / 2, s, t, 0, c);
        Draw.rect(ctx, cx + g, cy - t / 2, s, t, 0, c);
    }
}
