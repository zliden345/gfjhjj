package com.yosip.client.module.movement;

import net.minecraft.util.math.Vec3d;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class Spider extends Module {
    private final Setting.Num speed = num("Climb speed", 0.2, 0.1, 0.5, 0.05);

    public Spider() { super("Spider", Category.MOVEMENT, "Позволяет взбираться по стенам"); }

    @Override public void onTick() {
        if (!mc.player.horizontalCollision || mc.player.isSneaking() || mc.player.getAbilities().flying) return;
        Vec3d v = mc.player.getVelocity();
        mc.player.setVelocity(v.x, speed.get(), v.z);
        mc.player.fallDistance = 0;
    }
}
