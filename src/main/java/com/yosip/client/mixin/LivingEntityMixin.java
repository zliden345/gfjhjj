package com.yosip.client.mixin;

import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.movement.Step;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @Inject(method = "getStepHeight", at = @At("RETURN"), cancellable = true)
    private void yosip$step(CallbackInfoReturnable<Float> cir) {
        Step step = ModuleManager.get(Step.class);
        if (step != null && (Object) this == MinecraftClient.getInstance().player && step.isEnabled()) {
            cir.setReturnValue(Math.max(cir.getReturnValueF(), step.height.f()));
        }
    }
}
