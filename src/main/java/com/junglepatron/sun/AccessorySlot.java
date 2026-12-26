package com.junglepatron.sun;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;

public class AccessorySlot extends Slot {
    private final PlayerEntity owner;

    public AccessorySlot(PlayerEntity owner, int index) {
        super(Accessories.of(owner), index, Accessories.X, Accessories.Y + index * 18);
        this.owner = owner;
    }

    @Override
    public boolean canInsert(ItemStack stack) {
        return stack.getItem() instanceof AccessoryItem item && item.slot == getIndex();
    }

    @Override
    public int getMaxItemCount() { return 1; }

    @Override
    public boolean isEnabled() { return !(owner.getWorld().isClient && Accessories.hidden); }
}
