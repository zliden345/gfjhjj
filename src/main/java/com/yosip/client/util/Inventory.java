package com.yosip.client.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

import java.util.function.Predicate;

/** Helpers for the player inventory. Slot ids are those of the player screen handler. */
public final class Inventory {
    public static final int ARMOR_HEAD = 5, ARMOR_CHEST = 6, ARMOR_LEGS = 7, ARMOR_FEET = 8;
    public static final int MAIN_START = 9, END = 45, OFFHAND_BUTTON = 40;

    private static long lastClickTick = -100;
    private static long tick;

    private Inventory() {}

    public static void tick() { tick++; }

    /** Only one inventory module may click in a tick and only while no other container is open. */
    public static boolean canClick(int delayTicks) {
        var mc = MinecraftClient.getInstance();
        return mc.player != null
                && mc.player.currentScreenHandler == mc.player.playerScreenHandler
                && mc.player.currentScreenHandler.getCursorStack().isEmpty()
                && tick - lastClickTick > delayTicks;
    }

    public static void click(int slot, int button, SlotActionType action) {
        var mc = MinecraftClient.getInstance();
        lastClickTick = tick;
        mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, slot, button, action, mc.player);
    }

    /** @return screen handler slot id of the first match in inventory and hotbar, or -1. */
    public static int find(Predicate<ItemStack> filter) {
        var handler = MinecraftClient.getInstance().player.playerScreenHandler;
        for (int i = MAIN_START; i < END; i++) {
            if (filter.test(handler.getSlot(i).getStack())) return i;
        }
        return -1;
    }

    /** @return hotbar index 0..8 of the first match, or -1. */
    public static int findHotbar(Predicate<ItemStack> filter) {
        var inv = MinecraftClient.getInstance().player.getInventory();
        for (int i = 0; i < 9; i++) {
            if (filter.test(inv.getStack(i))) return i;
        }
        return -1;
    }
}
