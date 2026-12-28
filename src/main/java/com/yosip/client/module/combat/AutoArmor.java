package com.yosip.client.module.combat;

import com.yosip.client.util.Inventory;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class AutoArmor extends Module {
    private final Setting.Num delay = num("Delay (ticks)", 3, 0, 20, 1);
    private final Setting.Bool keepElytra = bool("Keep elytra", true);
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public AutoArmor() { super("AutoArmor", Category.COMBAT, "Надевает лучшую броню из инвентаря"); }

    @Override public void onTick() {
        if (mc.currentScreen != null || !Inventory.canClick(delay.i())) return;
        for (int i = 0; i < SLOTS.length; i++) {
            EquipmentSlot slot = SLOTS[i];
            ItemStack worn = mc.player.getEquippedStack(slot);
            if (keepElytra.get() && worn.isOf(Items.ELYTRA)) continue;
            double current = score(worn, slot);
            int best = -1;
            double bestScore = current;
            for (int s = Inventory.MAIN_START; s < Inventory.END; s++) {
                double value = score(mc.player.playerScreenHandler.getSlot(s).getStack(), slot);
                if (value > bestScore + 0.01) {
                    bestScore = value;
                    best = s;
                }
            }
            if (best < 0) continue;
            if (!worn.isEmpty()) {
                // Take the old piece off first, only when there is room for it.
                if (mc.player.getInventory().getEmptySlot() < 0) continue;
                Inventory.click(Inventory.ARMOR_HEAD + i, 0, SlotActionType.QUICK_MOVE);
            } else {
                Inventory.click(best, 0, SlotActionType.QUICK_MOVE);
            }
            return;
        }
    }

    private double score(ItemStack stack, EquipmentSlot slot) {
        EquippableComponent equip = stack.get(DataComponentTypes.EQUIPPABLE);
        if (stack.isEmpty() || equip == null || equip.slot() != slot) return 0;
        AttributeModifiersComponent mods = stack.get(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        double value = 0;
        if (mods != null) {
            for (AttributeModifiersComponent.Entry e : mods.modifiers()) {
                if (e.attribute().equals(EntityAttributes.ARMOR)) value += e.modifier().value();
                else if (e.attribute().equals(EntityAttributes.ARMOR_TOUGHNESS)) value += e.modifier().value() * 0.5;
            }
        }
        if (value <= 0) return 0;
        for (var entry : stack.getEnchantments().getEnchantmentEntries()) {
            if (entry.getKey().matchesKey(Enchantments.PROTECTION)) value += entry.getIntValue() * 0.75;
        }
        return value;
    }
}
