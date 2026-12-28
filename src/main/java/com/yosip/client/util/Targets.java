package com.yosip.client.util;

import com.yosip.client.core.FriendManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class Targets {
    private Targets() {}

    public static boolean matches(Entity e, boolean players, boolean mobs, boolean animals, boolean invisible) {
        var mc = MinecraftClient.getInstance();
        if (e == mc.player || !(e instanceof LivingEntity l) || !l.isAlive() || e instanceof ArmorStandEntity) return false;
        if (!invisible && e.isInvisible()) return false;
        if (e instanceof PlayerEntity p) {
            return players && !p.isSpectator() && !p.isCreative() && !FriendManager.isFriend(p);
        }
        return e instanceof Monster ? mobs : animals;
    }

    /** Angle in degrees between the crosshair and the entity. */
    public static float angleTo(Entity e) {
        var player = MinecraftClient.getInstance().player;
        float[] rot = Rotations.lookAt(e.getBoundingBox().getCenter());
        float dy = MathHelper.wrapDegrees(rot[0] - player.getYaw());
        float dp = rot[1] - player.getPitch();
        return (float) Math.hypot(dy, dp);
    }

    /** Distance from the eyes to the closest point of the hitbox. */
    public static double reachDistance(Entity e) {
        Vec3d eyes = MinecraftClient.getInstance().player.getEyePos();
        var box = e.getBoundingBox();
        Vec3d closest = new Vec3d(
                MathHelper.clamp(eyes.x, box.minX, box.maxX),
                MathHelper.clamp(eyes.y, box.minY, box.maxY),
                MathHelper.clamp(eyes.z, box.minZ, box.maxZ));
        return eyes.distanceTo(closest);
    }
}
