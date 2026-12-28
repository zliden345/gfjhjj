package com.yosip.client.module.movement;

import com.yosip.client.util.Movement;
import net.minecraft.util.math.Vec3d;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class Speed extends Module {
    private final Setting.Mode mode = mode("Mode", "Strafe", "Strafe", "BHop");
    private final Setting.Num speed = num("Blocks per second", 7.0, 4.0, 15.0, 0.5);

    public Speed() { super("Speed", Category.MOVEMENT, "Настраивает скорость передвижения"); }

    @Override public String suffix() { return mode.get(); }

    @Override public void onTick() {
        if (mc.player.isTouchingWater() || mc.player.isInLava() || mc.player.isClimbing()
                || mc.player.hasVehicle() || mc.player.isGliding() || mc.player.getAbilities().flying
                || mc.player.isSneaking() || !Movement.hasInput()) return;
        if (mode.is("BHop")) {
            if (mc.player.isOnGround()) mc.player.jump();
        }
        double perTick = speed.get() / 20.0;
        double[] dir = Movement.direction();
        Vec3d v = mc.player.getVelocity();
        mc.player.setVelocity(dir[0] * perTick, v.y, dir[1] * perTick);
    }
}
