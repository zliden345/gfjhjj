package com.junglepatron.mixin;

import com.junglepatron.sun.AccessorySlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerScreenHandler.class)
public abstract class PlayerScreenHandlerMixin extends ScreenHandler {
    protected PlayerScreenHandlerMixin(ScreenHandlerType<?> type, int syncId) { super(type, syncId); }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void junglepatron$slots(PlayerInventory inventory, boolean onServer, PlayerEntity owner, CallbackInfo ci) {
        for (int i = 0; i < 4; i++) addSlot(new AccessorySlot(owner, i));
    }
}
