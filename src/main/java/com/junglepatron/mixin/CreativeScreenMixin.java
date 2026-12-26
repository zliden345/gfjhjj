package com.junglepatron.mixin;

import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemGroup;
import net.minecraft.text.Text;
import com.junglepatron.sun.Accessories;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** В творческом инвентаре аксессуары надеваются правой кнопкой, слоты там не показываются. */
@Mixin(CreativeInventoryScreen.class)
public abstract class CreativeScreenMixin extends HandledScreen<CreativeInventoryScreen.CreativeScreenHandler> {
    private CreativeScreenMixin(CreativeInventoryScreen.CreativeScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Inject(method = "setSelectedTab", at = @At("TAIL"))
    private void junglepatron$hide(ItemGroup group, CallbackInfo ci) {
        SimpleInventory own = Accessories.of(client.player);
        handler.slots.removeIf(slot -> slot.inventory == own);
    }
}
