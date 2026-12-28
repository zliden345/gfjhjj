package com.yosip.client.mixin;

import com.yosip.client.YosipClient;
import net.minecraft.client.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public class KeyboardMixin {
    @Inject(method = "onKey", at = @At("HEAD"))
    private void yosip$binds(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
        YosipClient.onKey(window, key, action);
    }
}
