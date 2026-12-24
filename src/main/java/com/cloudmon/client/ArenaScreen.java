package com.cloudmon.client;

import com.cloudmon.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;

/** Список лидеров арен и полученные значки. */
class ArenaScreen extends BaseScreen {
    private final int badges;

    ArenaScreen(NbtCompound data) {
        super("Арена");
        badges = data.getInt("badges");
    }

    private int top() { return Math.max(16, height / 2 - 100); }

    @Override
    protected void init() {
        for (Gyms g : Gyms.values()) {
            String mark = (badges & (1 << g.ordinal())) != 0 ? "✔ " : "";
            button(Text.literal(mark + g.leader + " · " + g.element.title() + " · ур. " + g.level),
                width / 2 - 110, top() + g.ordinal() * 22, 220, "gym", g.ordinal());
        }
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        for (Gyms g : Gyms.values()) TypeIcons.draw(ctx, g.element, width / 2 - 106, top() + 5 + g.ordinal() * 22);
        ctx.drawCenteredTextWithShadow(textRenderer, "Значки: " + Integer.bitCount(badges) + " из " + Gyms.values().length,
            width / 2, top() - 12, 0xFFDD55);
    }
}
