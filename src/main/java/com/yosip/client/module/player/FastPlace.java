package com.yosip.client.module.player;

import com.yosip.client.mixin.MinecraftClientAccessor;
import net.minecraft.item.BlockItem;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class FastPlace extends Module {
    private final Setting.Num delay = num("Delay (ticks)", 0, 0, 3, 1);
    private final Setting.Bool blocksOnly = bool("Blocks only", true);

    public FastPlace() { super("FastPlace", Category.PLAYER, "Ускоряет установку блоков"); }

    @Override public void onTick() {
        if (blocksOnly.get() && !(mc.player.getMainHandStack().getItem() instanceof BlockItem)
                && !(mc.player.getOffHandStack().getItem() instanceof BlockItem)) return;
        MinecraftClientAccessor access = (MinecraftClientAccessor) mc;
        if (access.yosip$getItemUseCooldown() > delay.i()) access.yosip$setItemUseCooldown(delay.i());
    }
}
