package com.yosip.client.module.misc;

import com.yosip.client.util.Movement;
import net.minecraft.util.Hand;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class AntiAFK extends Module {
    private final Setting.Num interval = num("Interval (s)", 30, 5, 120, 5);
    private final Setting.Bool jump = bool("Jump", true);
    private final Setting.Bool rotate = bool("Turn", true);
    private final Setting.Bool swing = bool("Swing hand", true);
    private int idle;

    public AntiAFK() { super("AntiAFK", Category.MISC, "Не даёт серверу счесть вас AFK"); }

    @Override public void onTick() {
        if (Movement.hasInput() || mc.options.attackKey.isPressed() || mc.options.useKey.isPressed()) {
            idle = 0;
            return;
        }
        if (++idle < interval.i() * 20) return;
        idle = 0;
        if (jump.get() && mc.player.isOnGround()) mc.player.jump();
        if (rotate.get()) mc.player.setYaw(mc.player.getYaw() + 35f);
        if (swing.get()) mc.player.swingHand(Hand.MAIN_HAND);
    }
}
