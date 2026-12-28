package com.yosip.client.module.combat;

import com.yosip.client.util.Inventory;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class AutoTotem extends Module {
    private final Setting.Num health = num("Health below", 20, 1, 20, 1);
    private final Setting.Num delay = num("Delay (ticks)", 2, 0, 10, 1);

    public AutoTotem() { super("AutoTotem", Category.COMBAT, "Держит тотем бессмертия во второй руке"); }

    @Override public void onTick() {
        if (mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
        if (mc.player.getHealth() + mc.player.getAbsorptionAmount() > health.get()) return;
        if (!Inventory.canClick(delay.i())) return;
        int slot = Inventory.find(s -> s.isOf(Items.TOTEM_OF_UNDYING));
        if (slot >= 0) Inventory.click(slot, Inventory.OFFHAND_BUTTON, SlotActionType.SWAP);
    }
}
