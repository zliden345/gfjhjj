package com.cloudmon.client;

import com.cloudmon.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import java.util.*;

/** Список команды с моделями: в углу экрана и слева от инвентаря. */
final class TeamHud {
    static List<TeamState.Member> team = List.of();
    static boolean visible = true;

    private static final int FULL = 114, COMPACT = 34, ROW = 30;

    static void render(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!visible || client.world == null || client.options.hudHidden || client.currentScreen != null) return;
        for (int i = 0; i < team.size(); i++) row(ctx, i, 4, 4 + i * ROW, 128, 60, 4 + i * ROW + 14);
    }

    /** Команда слева от инвентаря; если места мало, остаются только модели. */
    static void renderBesideInventory(DrawContext ctx, HandledScreen<?> screen, int mouseX, int mouseY) {
        if (team.isEmpty()) return;
        int right = screen.x - 4;
        // Открытая книга рецептов сдвигает инвентарь вправо и занимает место слева от него.
        if (screen.x != (screen.width - screen.backgroundWidth) / 2) right = (screen.width - 147) / 2 - 86 - 32;
        int w = right >= FULL + 2 ? FULL : COMPACT;
        if (right < COMPACT + 2) return;
        int x = right - w, top = Math.max(2, (screen.height - team.size() * ROW) / 2);
        for (int i = 0; i < team.size(); i++) row(ctx, i, x, top + i * ROW, w, mouseX, mouseY);
        int i = (mouseY - top) / ROW;
        // Узкая панель: подробности во всплывающей подсказке.
        if (w == COMPACT && mouseX >= x && mouseX < x + w && mouseY >= top && i < team.size()) {
            TeamState.Member m = team.get(i);
            ctx.drawTooltip(MinecraftClient.getInstance().textRenderer, net.minecraft.text.Text.literal(
                m.species.title + " ур." + m.level + "  " + m.hp() + "/" + m.maxHp()), mouseX, mouseY);
        }
    }

    private static void row(DrawContext ctx, int i, int x, int y, int w, float mx, float my) {
        MinecraftClient client = MinecraftClient.getInstance();
        TeamState.Member m = team.get(i);
        ctx.fill(x, y, x + w, y + ROW - 2, i == 0 ? 0xE0305080 : 0xC0101820);
        ctx.fill(x, y, x + 2, y + ROW - 2, BaseScreen.color(m.species.element));
        Previews.draw(ctx, m.species, m.stones, x + 2, y, 31, ROW - 2, 14, mx, my);
        if (w <= COMPACT) return;
        var text = client.textRenderer;
        ctx.drawTextWithShadow(text, text.trimToWidth(m.species.title, w - 38), x + 36, y + 4, 0xFFFFFF);
        ctx.drawTextWithShadow(text, m.fainted ? "Без сил" : "Ур." + m.level + " " + m.hp() + "/" + m.maxHp(),
            x + 36, y + 14, m.fainted ? 0xFF5555 : 0xBBDDFF);
        TypeIcons.row(ctx, m.species.elements(), x + w - TypeIcons.width(m.species.elements()) - 2, y + 13);
        int bar = w - 40;
        ctx.fill(x + 36, y + 24, x + 36 + bar, y + 26, 0xFF000000);
        ctx.fill(x + 36, y + 24, x + 36 + bar * m.xp / m.needXp(), y + 26, 0xFF55CCFF);
    }
}
