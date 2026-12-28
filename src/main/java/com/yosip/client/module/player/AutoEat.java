package com.yosip.client.module.player;

import com.yosip.client.util.Inventory;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class AutoEat extends Module {
    private final Setting.Num hunger = num("Hunger below", 16, 1, 19, 1);
    private final Setting.Bool skipHarmful = bool("Skip harmful food", true);
    private int previousSlot = -1;

    public AutoEat() { super("AutoEat", Category.PLAYER, "Автоматически ест из хотбара"); }

    public boolean isEating() { return previousSlot >= 0; }

    @Override protected void onDisable() { stop(); }

    private void stop() {
        if (previousSlot < 0) return;
        mc.options.useKey.setPressed(false);
        if (mc.player != null) mc.player.getInventory().setSelectedSlot(previousSlot);
        previousSlot = -1;
    }

    @Override public void onTick() {
        int food = mc.player.getHungerManager().getFoodLevel();
        if (mc.currentScreen != null || mc.player.isDead()) {
            stop();
            return;
        }
        if (previousSlot >= 0) {
            boolean stillFood = isFood(mc.player.getMainHandStack());
            if (food >= 20 || (!mc.player.isUsingItem() && food > hunger.i()) || !stillFood) {
                stop();
                return;
            }
            mc.options.useKey.setPressed(true);
            return;
        }
        if (food > hunger.i()) return;
        int slot = Inventory.findHotbar(this::isFood);
        if (slot < 0) return;
        previousSlot = mc.player.getInventory().selectedSlot;
        mc.player.getInventory().setSelectedSlot(slot);
        mc.options.useKey.setPressed(true);
    }

    private boolean isFood(ItemStack s) {
        if (s.isEmpty() || !s.contains(DataComponentTypes.FOOD)) return false;
        if (!skipHarmful.get()) return true;
        return !(s.isOf(Items.ROTTEN_FLESH) || s.isOf(Items.SPIDER_EYE) || s.isOf(Items.POISONOUS_POTATO)
                || s.isOf(Items.PUFFERFISH) || s.isOf(Items.CHICKEN) || s.isOf(Items.CHORUS_FRUIT)
                || s.isOf(Items.SUSPICIOUS_STEW));
    }
}
