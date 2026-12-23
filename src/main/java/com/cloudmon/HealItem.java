package com.cloudmon;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** Зелье лечит здоровье, ягода возрождения поднимает того, кто без сил. */
public class HealItem extends Item {
    public final int amount;
    public final boolean revive;

    public HealItem(int amount, boolean revive, Settings settings) {
        super(settings);
        this.amount = amount;
        this.revive = revive;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (user instanceof ServerPlayerEntity p && Menus.heal(p, this))
            user.getStackInHand(hand).decrementUnlessCreative(1, user);
        return ActionResult.SUCCESS;
    }
}
