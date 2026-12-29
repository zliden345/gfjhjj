package com.yosip.client.module.render;

import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.Deque;

public class Trails extends Module {
    public final Setting.Color trailColor = color("Color", 0xEC4899);
    private final Setting.Num length = num("Length (ticks)", 20, 5, 60, 5);
    private final Deque<Vec3d> points = new ArrayDeque<>();

    public Trails() { super("Trails", Category.RENDER, "Шлейф за игроком (видно от 3-го лица)"); }

    public Deque<Vec3d> points() { return points; }

    @Override protected void onDisable() { points.clear(); }

    @Override public void onTick() {
        points.addLast(mc.player.getPos());
        while (points.size() > length.i()) points.removeFirst();
    }
}
