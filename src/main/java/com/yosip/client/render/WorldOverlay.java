package com.yosip.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.render.ESP;
import com.yosip.client.module.render.ItemESP;
import com.yosip.client.module.render.PlayerESP;
import com.yosip.client.module.render.StorageESP;
import com.yosip.client.module.render.Tracers;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Boxes and tracers drawn through walls, plus the camera data used to project name tags. */
public final class WorldOverlay {
    private record Shape(Box box, int color) {}
    private record Line(Vec3d to, int color) {}

    static final Matrix4f VIEW = new Matrix4f(), PROJECTION = new Matrix4f();
    static Vec3d camera = Vec3d.ZERO;
    /** How many shapes the last frame drew; used by diagnostics. */
    public static int drawn;
    public static int cosmetics;

    private WorldOverlay() {}

    public static void render(WorldRenderContext context) {
        MinecraftClient mc = MinecraftClient.getInstance();
        VIEW.set(context.positionMatrix());
        PROJECTION.set(context.projectionMatrix());
        camera = context.camera().getPos();
        drawn = 0;
        if (mc.player == null || mc.world == null) return;

        float delta = context.tickCounter().getTickDelta(false);
        List<Shape> shapes = new ArrayList<>();
        List<Line> lines = new ArrayList<>();
        ESP esp = ModuleManager.get(ESP.class);
        PlayerESP players = ModuleManager.get(PlayerESP.class);
        ItemESP items = ModuleManager.get(ItemESP.class);
        Tracers tracers = ModuleManager.get(Tracers.class);
        for (Entity e : mc.world.getEntities()) {
            if (e == mc.player) continue;
            Vec3d pos = e.getLerpedPos(delta);
            Box box = e.getBoundingBox().offset(pos.subtract(e.getPos()));
            if (players.matches(e) && players.box()) shapes.add(new Shape(box, players.colorOf(e)));
            if (esp.matches(e) && esp.box()) shapes.add(new Shape(box, esp.colorOf(e)));
            if (items.matches(e) && items.box()) shapes.add(new Shape(box, items.itemColor.get()));
            if (tracers.isEnabled() && tracers.matches(e)) {
                lines.add(new Line(pos.add(0, e.getHeight() / 2, 0), tracers.colorOf(e)));
            }
        }
        StorageESP storage = ModuleManager.get(StorageESP.class);
        if (storage.isEnabled()) {
            for (StorageESP.Found f : storage.found()) shapes.add(new Shape(new Box(f.pos()).contract(0.02), f.color()));
        }
        drawn = shapes.size() + lines.size();
        cosmetics = Cosmetics.render(context, delta, VIEW, camera);
        if (drawn == 0) return;

        Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.identity();
        stack.mul(VIEW);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        if (!shapes.isEmpty()) {
            BufferBuilder fill = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
            for (Shape s : shapes) faces(fill, s.box().offset(camera.multiply(-1)), 0x30000000 | s.color());
            BufferRenderer.drawWithGlobalProgram(fill.end());
        }
        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        for (Shape s : shapes) edges(buffer, s.box().offset(camera.multiply(-1)), 0xFF000000 | s.color());
        // Tracers start a little in front of the camera, which is the middle of the screen.
        Vector3f start = context.camera().getRotation().transform(new Vector3f(0, 0, -0.5f));
        for (Line l : lines) {
            Vec3d to = l.to().subtract(camera);
            buffer.vertex(start.x, start.y, start.z).color(0xFF000000 | l.color());
            buffer.vertex((float) to.x, (float) to.y, (float) to.z).color(0xFF000000 | l.color());
        }
        BufferRenderer.drawWithGlobalProgram(buffer.end());

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        stack.popMatrix();
    }

    private static float[][] corners(Box b) {
        float x0 = (float) b.minX, y0 = (float) b.minY, z0 = (float) b.minZ;
        float x1 = (float) b.maxX, y1 = (float) b.maxY, z1 = (float) b.maxZ;
        return new float[][]{{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1},
                {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
    }

    private static final int[] EDGES = {0, 1, 1, 2, 2, 3, 3, 0, 4, 5, 5, 6, 6, 7, 7, 4, 0, 4, 1, 5, 2, 6, 3, 7};
    private static final int[] FACES = {0, 1, 2, 3, 4, 7, 6, 5, 0, 4, 5, 1, 1, 5, 6, 2, 2, 6, 7, 3, 3, 7, 4, 0};

    private static void edges(BufferBuilder b, Box box, int color) { emit(b, corners(box), EDGES, color); }
    private static void faces(BufferBuilder b, Box box, int color) { emit(b, corners(box), FACES, color); }

    private static void emit(BufferBuilder b, float[][] c, int[] order, int color) {
        for (int i : order) b.vertex(c[i][0], c[i][1], c[i][2]).color(color);
    }
}
