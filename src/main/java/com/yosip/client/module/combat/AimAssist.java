package com.yosip.client.module.combat;

import com.yosip.client.core.ModuleManager;
import com.yosip.client.util.Rotations;
import com.yosip.client.util.Targets;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class AimAssist extends Module {
    private final Setting.Num range = num("Range", 4.5, 2.0, 8.0, 0.1);
    private final Setting.Num fov = num("FOV", 60, 10, 180, 5);
    private final Setting.Num speed = num("Speed", 4, 0.5, 20, 0.5);
    private final Setting.Bool vertical = bool("Vertical", true);
    private final Setting.Bool onlyWeapon = bool("Only while attacking", false);
    private final Setting.Bool players = bool("Players", true);
    private final Setting.Bool mobs = bool("Hostiles", true);
    private final Setting.Bool animals = bool("Animals", false);

    public AimAssist() { super("AimAssist", Category.COMBAT, "Плавно помогает наводиться на цель"); }

    @Override public void onTick() {
        if (mc.currentScreen != null || ModuleManager.get(KillAura.class).target() != null) return;
        if (onlyWeapon.get() && !mc.options.attackKey.isPressed()) return;
        Entity best = null;
        float bestAngle = fov.f() / 2;
        for (Entity e : mc.world.getEntities()) {
            if (!Targets.matches(e, players.get(), mobs.get(), animals.get(), false)) continue;
            if (Targets.reachDistance(e) > range.get() || !mc.player.canSee(e)) continue;
            float angle = Targets.angleTo(e);
            if (angle < bestAngle) {
                bestAngle = angle;
                best = e;
            }
        }
        if (best == null) return;
        float[] want = Rotations.lookAt(best.getBoundingBox().getCenter());
        float step = speed.f();
        float yaw = mc.player.getYaw() + MathHelper.clamp(want[0] - mc.player.getYaw(), -step, step);
        float pitch = mc.player.getPitch();
        if (vertical.get()) pitch += MathHelper.clamp(want[1] - pitch, -step, step);
        Rotations.request(yaw, pitch, Rotations.COMBAT, false);
    }
}
