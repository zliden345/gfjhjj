package com.yosip.client.module.player;

import com.yosip.client.mixin.InteractionManagerAccessor;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class FastBreak extends Module {
    public final Setting.Num multiplier = num("Speed multiplier", 1.4, 1.0, 3.0, 0.1);
    private final Setting.Bool noDelay = bool("No break delay", true);

    public FastBreak() { super("FastBreak", Category.PLAYER, "Ускоряет разрушение блоков"); }

    @Override public String suffix() { return "x" + multiplier.display(); }

    @Override public void onTick() {
        if (noDelay.get()) ((InteractionManagerAccessor) mc.interactionManager).yosip$setBlockBreakingCooldown(0);
    }
}
