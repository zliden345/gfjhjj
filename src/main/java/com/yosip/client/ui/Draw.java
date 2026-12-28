package com.yosip.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

/** Smooth rounded shapes and text in the client font. */
public final class Draw {
    private static final Identifier REGULAR = Identifier.of("yosip", "inter");
    private static final Identifier BOLD = Identifier.of("yosip", "bold");
    private static final int STEPS = 8;

    private Draw() {}

    public static void rect(DrawContext ctx, float x, float y, float w, float h, float radius, int color) {
        if (w <= 0 || h <= 0 || color >>> 24 == 0) return;
        float r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        float feather = (float) (1.0 / MinecraftClient.getInstance().getWindow().getScaleFactor());
        ctx.draw();
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        float[][] inner = outline(x, y, w, h, r, 0);

        BufferBuilder fill = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        fill.vertex(m, x + w / 2, y + h / 2, 0).color(color);
        for (float[] p : inner) fill.vertex(m, p[0], p[1], 0).color(color);
        fill.vertex(m, inner[0][0], inner[0][1], 0).color(color);
        BufferRenderer.drawWithGlobalProgram(fill.end());

        if (r > 0) {
            // One physical pixel fading to transparent gives anti-aliased corners.
            float[][] outer = outline(x, y, w, h, r, feather);
            BufferBuilder edge = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
            for (int i = 0; i <= inner.length; i++) {
                int j = i % inner.length;
                edge.vertex(m, inner[j][0], inner[j][1], 0).color(color);
                edge.vertex(m, outer[j][0], outer[j][1], 0).color(color & 0x00FFFFFF);
            }
            BufferRenderer.drawWithGlobalProgram(edge.end());
        }
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static float[][] outline(float x, float y, float w, float h, float r, float grow) {
        float[][] points = new float[4 * (STEPS + 1)][];
        float[][] corners = {{x + w - r, y + h - r}, {x + r, y + h - r}, {x + r, y + r}, {x + w - r, y + r}};
        int n = 0;
        for (int c = 0; c < 4; c++) {
            for (int i = 0; i <= STEPS; i++) {
                double a = Math.toRadians(c * 90 + i * 90.0 / STEPS);
                points[n++] = new float[]{corners[c][0] + (float) Math.cos(a) * (r + grow),
                        corners[c][1] + (float) Math.sin(a) * (r + grow)};
            }
        }
        return points;
    }

    private static Text styled(String s, boolean bold) {
        if (!Theme.settings().customFont.get()) return Text.literal(s);
        return Text.literal(s).setStyle(Style.EMPTY.withFont(bold ? BOLD : REGULAR));
    }

    public static int width(String s) { return MinecraftClient.getInstance().textRenderer.getWidth(styled(s, false)); }
    public static int boldWidth(String s) { return MinecraftClient.getInstance().textRenderer.getWidth(styled(s, true)); }

    public static void text(DrawContext ctx, String s, float x, float y, int color) { draw(ctx, s, x, y, color, false); }
    public static void bold(DrawContext ctx, String s, float x, float y, int color) { draw(ctx, s, x, y, color, true); }

    private static void draw(DrawContext ctx, String s, float x, float y, int color, boolean bold) {
        // Minecraft treats a near zero alpha as fully opaque, so such text is skipped.
        if (color >>> 24 < 8) return;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0);
        ctx.drawText(MinecraftClient.getInstance().textRenderer, styled(s, bold), 0, 0, color, false);
        ctx.getMatrices().pop();
    }

    public static String trim(String s, int max) {
        if (width(s) <= max) return s;
        while (!s.isEmpty() && width(s + "…") > max) s = s.substring(0, s.length() - 1);
        return s + "…";
    }
}
