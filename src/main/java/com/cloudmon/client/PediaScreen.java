package com.cloudmon.client;

import com.cloudmon.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import java.util.*;

/** Клаудпедия: кого видел, кого поймал, где искать. */
class PediaScreen extends BaseScreen {
    private static final int COLUMNS = 8, CELL_W = 26, CELL_H = 32;
    private static int selected = 0;
    private final Set<String> seen = new HashSet<>(), caught = new HashSet<>();

    PediaScreen(NbtCompound data) {
        super("Клаудпедия");
        for (String id : data.getString("seen").split(",")) seen.add(id);
        for (String id : data.getString("caught").split(",")) caught.add(id);
    }

    private int left() { return width / 2 - 157; }
    private int top() { return Math.max(14, height / 2 - 90); }

    private boolean known(Species s) { return seen.contains(s.id) || caught.contains(s.id); }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("Таблица типов"), b -> client.setScreen(new TypeChartScreen(this)))
            .dimensions(width / 2 - 104, top() + 172, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Закрыть"), b -> close())
            .dimensions(width / 2 + 4, top() + 172, 100, 20).build());
    }

    private int at(double mx, double my) {
        if (mx < left() || my < top() || mx >= left() + COLUMNS * CELL_W) return -1;
        int i = (int) (my - top()) / CELL_H * COLUMNS + (int) (mx - left()) / CELL_W;
        return i < Species.values().length ? i : -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        int i = at(mx, my);
        if (i < 0) return false;
        selected = i;
        return true;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        super.renderBackground(ctx, mx, my, delta);
        for (int i = 0; i < Species.values().length; i++) {
            int x = left() + i % COLUMNS * CELL_W, y = top() + i / COLUMNS * CELL_H;
            ctx.fill(x, y, x + CELL_W - 2, y + CELL_H - 2, i == selected ? 0xF02C4470 : 0xE0182030);
            if (caught.contains(Species.values()[i].id)) ctx.fill(x, y + CELL_H - 4, x + CELL_W - 2, y + CELL_H - 2, 0xFF55DD66);
        }
        panel(ctx, left() + 210, top(), 104, 158, 0xFF667799);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        Species[] all = Species.values();
        ctx.drawCenteredTextWithShadow(textRenderer, "Клаудпедия: поймано " + Arrays.stream(all).filter(s -> caught.contains(s.id)).count()
            + " из " + all.length, width / 2, top() - 11, 0xFFFFFF);
        for (int i = 0; i < all.length; i++) {
            int x = left() + i % COLUMNS * CELL_W, y = top() + i / COLUMNS * CELL_H;
            if (known(all[i])) Previews.draw(ctx, all[i], 0, x + 1, y + 1, CELL_W - 4, CELL_H - 6, 11, mx, my);
            else ctx.drawCenteredTextWithShadow(textRenderer, "?", x + CELL_W / 2 - 1, y + 10, 0x777777);
        }
        Species s = all[selected];
        int x = left() + 214, middle = left() + 262;
        if (!known(s)) {
            ctx.drawCenteredTextWithShadow(textRenderer, "???", middle, top() + 6, 0x999999);
            text(ctx, s.habitat(), x, top() + 24);
            return;
        }
        ctx.drawCenteredTextWithShadow(textRenderer, s.title, middle, top() + 4, color(s.element));
        TypeIcons.row(ctx, s.elements(), middle - TypeIcons.width(s.elements()) / 2, top() + 14);
        Previews.draw(ctx, s, 0, x, top() + 24, 96, 60, 30, mx, my);
        int y = text(ctx, s.habitat(), x, top() + 88);
        if (s == Species.FAIR) text(ctx, "С 26 ур.: камень огня, воды или электро", x, y + 4);
        if (s.evolution() != null) text(ctx, "Эволюция с " + s.evolveLevel() + " ур. в " + s.evolution().title, x, y + 4);
    }

    /** Текст с переносом строк; возвращает высоту, на которой он закончился. */
    private int text(DrawContext ctx, String value, int x, int y) {
        for (var line : textRenderer.wrapLines(Text.literal(value), 98)) {
            ctx.drawTextWithShadow(textRenderer, line, x, y, 0xDDDDDD);
            y += 10;
        }
        return y;
    }
}
