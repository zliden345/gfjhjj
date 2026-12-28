package com.yosip.client.mixin;

import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.misc.MiddleClickFriend;
import com.yosip.client.module.render.ESP;
import com.yosip.client.module.render.ItemESP;
import com.yosip.client.module.render.PlayerESP;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
    @Inject(method = "hasOutline", at = @At("RETURN"), cancellable = true)
    private void yosip$outline(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        ESP esp = ModuleManager.get(ESP.class);
        PlayerESP players = ModuleManager.get(PlayerESP.class);
        ItemESP items = ModuleManager.get(ItemESP.class);
        if (esp != null && (esp.matches(entity) && esp.outline()
                || players.matches(entity) && players.outline()
                || items.matches(entity) && items.outline())) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "doItemPick", at = @At("HEAD"), cancellable = true)
    private void yosip$friend(CallbackInfo ci) {
        MiddleClickFriend friends = ModuleManager.get(MiddleClickFriend.class);
        if (friends != null && friends.handlePick()) ci.cancel();
    }
}
