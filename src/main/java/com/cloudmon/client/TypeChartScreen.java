package com.cloudmon.client;

import com.cloudmon.Element;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import java.util.List;

/** Таблица: кого контрит каждый тип и кто контрит его. */
class TypeChartScreen extends BaseScreen {
    private final Screen parent;

    TypeChartScreen(Screen parent) {
        super("Таблица типов");
        this.parent = parent;
    }

    private int left() { return width / 2 - 155; }
    private int top() { return Math.max(24, height / 2 - 82); }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("Назад"), b -> client.setScreen(parent))
            .dimensions(width / 2 - 50, top() + 9 * 16 + 6, 100, 20).build());
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        super.renderBackground(ctx, mx, my, delta);
        panel(ctx, left(), top() - 14, 310, 9 * 16 + 16, 0xFF667799);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        int x = left() + 6, y = top();
        ctx.drawTextWithShadow(textRenderer, "Тип", x, y - 11, 0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Сильно по", x + 76, y - 11, 0x66FF66);
        ctx.drawTextWithShadow(textRenderer, "Слабо по", x + 150, y - 11, 0xFF7777);
        ctx.drawTextWithShadow(textRenderer, "Его контрят", x + 224, y - 11, 0xFFDD55);
        for (Element element : Element.values()) {
            if (element == Element.NORMAL) continue;
            TypeIcons.draw(ctx, element, x, y + 1);
            ctx.drawTextWithShadow(textRenderer, element.title(), x + 13, y + 2, color(element));
            icons(ctx, element.strongAgainst(), x + 76, y + 1);
            icons(ctx, element.weakAgainst(), x + 150, y + 1);
            icons(ctx, element.counters(), x + 224, y + 1);
            y += 16;
        }
    }

    private void icons(DrawContext ctx, List<Element> list, int x, int y) {
        if (list.isEmpty()) ctx.drawTextWithShadow(textRenderer, "—", x, y + 1, 0x777777);
        else TypeIcons.row(ctx, list, x, y);
    }
}
