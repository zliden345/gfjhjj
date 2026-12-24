package com.cloudmon.client;

import com.cloudmon.CloudmonMod;
import com.cloudmon.Element;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;
import java.util.List;
import java.util.Locale;

/** Нарисованные значки типов (9x9). */
final class TypeIcons {
    static final int SIZE = 9;

    static void draw(DrawContext ctx, Element element, int x, int y) {
        Identifier id = Identifier.of(CloudmonMod.ID, "textures/gui/type/" + element.name().toLowerCase(Locale.ROOT) + ".png");
        ctx.drawTexture(RenderLayer::getGuiTextured, id, x, y, 0, 0, SIZE, SIZE, SIZE, SIZE);
    }

    /** Несколько значков в ряд. */
    static void row(DrawContext ctx, List<Element> elements, int x, int y) {
        for (int i = 0; i < elements.size(); i++) draw(ctx, elements.get(i), x + i * (SIZE + 1), y);
    }

    static int width(List<?> elements) { return elements.size() * (SIZE + 1) - 1; }
}
