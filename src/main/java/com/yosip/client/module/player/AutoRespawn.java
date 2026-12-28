package com.yosip.client.module.player;

import net.minecraft.client.gui.screen.DeathScreen;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class AutoRespawn extends Module {
    private final Setting.Num delay = num("Delay (ticks)", 10, 0, 60, 1);
    private int waited;

    public AutoRespawn() { super("AutoRespawn", Category.PLAYER, "Автоматически возрождает после смерти"); }

    @Override public void onTick() {
        if (!(mc.currentScreen instanceof DeathScreen)) {
            waited = 0;
            return;
        }
        if (++waited <= delay.i()) return;
        mc.player.requestRespawn();
        mc.setScreen(null);
        waited = 0;
    }
}
