package com.junglepatron.sun;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

public class AccessoryItem extends Item {
    public final int slot;

    public AccessoryItem(int slot, Settings settings) {
        super(settings);
        this.slot = slot;
    }

    /** Надевает предмет из руки, а старый аксессуар возвращает в руку. */
    public void equip(PlayerEntity player, ItemStack held) {
        ItemStack old = Accessories.of(player).getStack(slot);
        Accessories.of(player).setStack(slot, held.copyWithCount(1));
        player.setStackInHand(Hand.MAIN_HAND, old);
        player.playSound(SoundEvents.ITEM_ARMOR_EQUIP_GOLD.value(), 1f, 1f);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
        if (!world.isClient) equip(user, user.getStackInHand(hand));
        return ActionResult.SUCCESS;
    }
}
