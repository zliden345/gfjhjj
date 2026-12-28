package com.yosip.client.mixin;

import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.render.FullBright;
import net.minecraft.client.option.GameOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameOptions.class)
public class GameOptionsMixin {
    /** options.txt must get the real gamma, not the FullBright one. */
    @Inject(method = "write", at = @At("HEAD"))
    private void yosip$keepGamma(CallbackInfo ci) {
        FullBright bright = ModuleManager.get(FullBright.class);
        if (bright != null) bright.restore();
    }
}
