package com.yosip.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.yosip.client.core.FriendManager;
import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.render.ChinaHat;
import com.yosip.client.module.render.JumpCircles;
import com.yosip.client.module.render.Trails;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

import java.util.ArrayList;
import java.util.List;

/** Decorations in the world. Unlike the ESP shapes they are hidden behind walls. */
final class Cosmetics {
    private record Quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int first, int second) {}

    private static final int SEGMENTS = 40;

    private Cosmetics() {}

    /** @return how many decorations were drawn. */
    static int render(WorldRenderContext context, float delta, Matrix4f view, Vec3d camera) {
        MinecraftClient mc = MinecraftClient.getInstance();
        List<Quad> quads = new ArrayList<>();
        int count = 0;

        ChinaHat hat = ModuleManager.get(ChinaHat.class);
        if (hat.isEnabled()) {
            for (PlayerEntity p : mc.world.getPlayers()) {
                boolean self = p == mc.player;
                if (self && !context.camera().isThirdPerson()) continue;
                if (!self && !(hat.friends.get() && FriendManager.isFriend(p))) continue;
                Vec3d base = p.getLerpedPos(delta).add(0, p.getHeight() + 0.02, 0);
                cone(quads, base, hat.radius.get(), hat.hatColor.get());
                count++;
            }
        }

        JumpCircles jumps = ModuleManager.get(JumpCircles.class);
        if (jumps.isEnabled()) {
            for (JumpCircles.Circle c : jumps.circles()) {
                float age = Math.min(1f, (System.currentTimeMillis() - c.born()) / (float) JumpCircles.LIFE_MS);
                double outer = 0.2 + jumps.size.get() * Math.sqrt(age);
                ring(quads, c.pos(), Math.max(0, outer - 0.3), outer, (int) ((1 - age) * 220) << 24 | jumps.circleColor.get());
                count++;
            }
        }

        Trails trails = ModuleManager.get(Trails.class);
        if (trails.isEnabled() && context.camera().isThirdPerson() && trails.points().size() > 1) {
            List<Vec3d> points = new ArrayList<>(trails.points());
            points.set(points.size() - 1, mc.player.getLerpedPos(delta));
            for (int i = 1; i < points.size(); i++) {
                int alpha = 180 * i / points.size();
                int color = alpha << 24 | trails.trailColor.get();
                Vec3d a = points.get(i - 1), b = points.get(i);
                quads.add(new Quad(a.add(0, 0.1, 0), b.add(0, 0.1, 0), b.add(0, 0.9, 0), a.add(0, 0.9, 0), color, color));
            }
            count++;
        }
        if (quads.isEmpty()) return 0;

        Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.identity();
        stack.mul(view);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        for (Quad q : quads) {
            vertex(buffer, q.a().subtract(camera), q.first());
            vertex(buffer, q.b().subtract(camera), q.first());
            vertex(buffer, q.c().subtract(camera), q.second());
            vertex(buffer, q.d().subtract(camera), q.second());
        }
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        stack.popMatrix();
        return count;
    }

    private static void vertex(BufferBuilder b, Vec3d v, int color) {
        b.vertex((float) v.x, (float) v.y, (float) v.z).color(color);
    }

    private static Vec3d around(Vec3d center, double radius, int i) {
        double angle = Math.PI * 2 * i / SEGMENTS;
        return center.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
    }

    private static void cone(List<Quad> quads, Vec3d base, double radius, int rgb) {
        Vec3d tip = base.add(0, 0.3, 0);
        for (int i = 0; i < SEGMENTS; i++) {
            quads.add(new Quad(around(base, radius, i), around(base, radius, i + 1), tip, tip, 0x90000000 | rgb, 0xE0000000 | rgb));
        }
    }

    private static void ring(List<Quad> quads, Vec3d center, double inner, double outer, int color) {
        for (int i = 0; i < SEGMENTS; i++) {
            quads.add(new Quad(around(center, outer, i), around(center, outer, i + 1),
                    around(center, inner, i + 1), around(center, inner, i), color, color & 0x00FFFFFF));
        }
    }
}
