package com.yosip.client.util;

import net.minecraft.client.MinecraftClient;

public final class Movement {
    private Movement() {}

    public static boolean hasInput() {
        var input = MinecraftClient.getInstance().player.input;
        return input.movementForward != 0 || input.movementSideways != 0;
    }

    /** Horizontal unit vector {x, z} of where the movement keys point. */
    public static double[] direction() {
        var player = MinecraftClient.getInstance().player;
        double f = player.input.movementForward, s = player.input.movementSideways;
        double length = Math.hypot(f, s);
        if (length < 1e-4) return new double[]{0, 0};
        f /= length;
        s /= length;
        double yaw = Math.toRadians(player.getYaw());
        return new double[]{s * Math.cos(yaw) - f * Math.sin(yaw), f * Math.cos(yaw) + s * Math.sin(yaw)};
    }
}
