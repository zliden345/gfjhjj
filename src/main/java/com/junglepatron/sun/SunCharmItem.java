package com.junglepatron.sun;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** Амулет солнца: призывает Зной, только днём в верхнем мире. */
public class SunCharmItem extends Item {
    public SunCharmItem(Settings settings) { super(settings); }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (!(world instanceof ServerWorld server)) return ActionResult.SUCCESS;
        ItemStack stack = user.getStackInHand(hand);
        if (Heatwave.start(server)) stack.decrementUnlessCreative(1, user);
        else user.sendMessage(Text.translatable("message.junglepatron.charm_fail").formatted(Formatting.GRAY), true);
        return ActionResult.SUCCESS;
    }
}
