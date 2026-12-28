package com.yosip.client.ui;

import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.misc.ClientSettings;

public final class Theme {
    public static final int BACKGROUND = 0x0D0D11, PANEL = 0x141419, CARD = 0x1C1C23, HOVER = 0x262630,
            TEXT = 0xECECF1, MUTED = 0x8B8B99, TRACK = 0x34343F;

    private Theme() {}

    public static ClientSettings settings() { return ModuleManager.get(ClientSettings.class); }
    public static int accent() { return settings().accent.get(); }

    public static int argb(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255)));
        return a << 24 | rgb & 0xFFFFFF;
    }

    public static int mix(int from, int to, float t) {
        int r = (int) ((from >> 16 & 255) + ((to >> 16 & 255) - (from >> 16 & 255)) * t);
        int g = (int) ((from >> 8 & 255) + ((to >> 8 & 255) - (from >> 8 & 255)) * t);
        int b = (int) ((from & 255) + ((to & 255) - (from & 255)) * t);
        return r << 16 | g << 8 | b;
    }

    /** Frame independent easing towards a target; jumps when animations are off. */
    public static float approach(float value, float target, float seconds) {
        ClientSettings s = settings();
        if (!s.animations.get()) return target;
        float k = 1f - (float) Math.exp(-14f * s.animationSpeed.f() * Math.min(seconds, 0.1f));
        float next = value + (target - value) * k;
        return Math.abs(target - next) < 0.002f ? target : next;
    }
}
