package com.yosip.client.module.world;

import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ShulkerBoxScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class ChestStealer extends Module {
    private final Setting.Num delay = num("Delay (ticks)", 2, 0, 10, 1);
    private final Setting.Bool autoClose = bool("Close when done", true);
    private int wait;

    public ChestStealer() { super("ChestStealer", Category.WORLD, "Забирает всё из открытых сундуков"); }

    @Override public void onTick() {
        ScreenHandler handler = mc.player.currentScreenHandler;
        int size;
        if (handler instanceof GenericContainerScreenHandler chest) size = chest.getRows() * 9;
        else if (handler instanceof ShulkerBoxScreenHandler) size = 27;
        else {
            wait = 3;
            return;
        }
        if (mc.currentScreen == null || wait-- > 0) return;
        wait = delay.i();
        for (int i = 0; i < size; i++) {
            var stack = handler.getSlot(i).getStack();
            if (stack.isEmpty() || !fits(stack)) continue;
            mc.interactionManager.clickSlot(handler.syncId, i, 0, SlotActionType.QUICK_MOVE, mc.player);
            return;
        }
        if (autoClose.get()) mc.player.closeHandledScreen();
    }

    private boolean fits(net.minecraft.item.ItemStack stack) {
        var inv = mc.player.getInventory();
        return inv.getEmptySlot() >= 0 || inv.getOccupiedSlotWithRoomForStack(stack) >= 0;
    }
}
