package com.yosip.client.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * One owner of the look direction per tick, so that combat and world modules never fight over it.
 * The highest priority wins. Silent rotations are only applied to the outgoing movement packet.
 */
public final class Rotations {
    public static final int NUKER = 10, SCAFFOLD = 20, COMBAT = 30;

    private static int priority;
    private static int ttl;
    private static float yaw, pitch;

    private Rotations() {}

    public static void tick() {
        if (ttl > 0 && --ttl == 0) priority = 0;
    }

    public static boolean request(float newYaw, float newPitch, int newPriority, boolean silent) {
        if (ttl > 0 && newPriority < priority) return false;
        priority = newPriority;
        var player = MinecraftClient.getInstance().player;
        if (silent) {
            yaw = newYaw;
            pitch = newPitch;
            ttl = 2;
        } else if (player != null) {
            ttl = 0;
            player.setYaw(newYaw);
            player.setPitch(newPitch);
        }
        return true;
    }

    public static boolean active() { return ttl > 0; }
    public static float yaw() { return yaw; }
    public static float pitch() { return pitch; }

    /** Yaw and pitch from the player's eyes to a point. The yaw stays continuous with the current one. */
    public static float[] lookAt(Vec3d target) {
        var player = MinecraftClient.getInstance().player;
        Vec3d d = target.subtract(player.getEyePos());
        float wantYaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90f;
        float wantPitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        float y = player.getYaw() + MathHelper.wrapDegrees(wantYaw - player.getYaw());
        return new float[]{y, MathHelper.clamp(wantPitch, -90f, 90f)};
    }
}
