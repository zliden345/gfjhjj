package com.yosip.client.module.render;

import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

public class JumpCircles extends Module {
    public record Circle(Vec3d pos, long born) {}

    public static final long LIFE_MS = 1200;
    public final Setting.Color circleColor = color("Color", 0x06B6D4);
    public final Setting.Num size = num("Size", 1.5, 0.5, 3.0, 0.1);
    private final List<Circle> circles = new ArrayList<>();
    private boolean wasOnGround;

    public JumpCircles() { super("JumpCircles", Category.RENDER, "Расходящийся круг при прыжке"); }

    public List<Circle> circles() { return circles; }

    @Override protected void onDisable() { circles.clear(); }

    @Override public void onTick() {
        circles.removeIf(c -> System.currentTimeMillis() - c.born() > LIFE_MS);
        boolean onGround = mc.player.isOnGround();
        if (wasOnGround && !onGround && mc.player.getVelocity().y > 0) {
            circles.add(new Circle(new Vec3d(mc.player.getX(), mc.player.prevY + 0.05, mc.player.getZ()), System.currentTimeMillis()));
        }
        wasOnGround = onGround;
    }
}
