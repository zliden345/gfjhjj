package com.yosip.client.mixin;

import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.combat.Reach;
import com.yosip.client.module.movement.SafeWalk;
import com.yosip.client.module.player.FastBreak;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public class PlayerEntityMixin {
    private boolean yosip$self() {
        return (Object) this == MinecraftClient.getInstance().player;
    }

    @Inject(method = "clipAtLedge", at = @At("HEAD"), cancellable = true)
    private void yosip$safeWalk(CallbackInfoReturnable<Boolean> cir) {
        if (yosip$self() && ModuleManager.on(SafeWalk.class)) cir.setReturnValue(true);
    }

    @Inject(method = "getEntityInteractionRange", at = @At("RETURN"), cancellable = true)
    private void yosip$entityReach(CallbackInfoReturnable<Double> cir) {
        Reach reach = ModuleManager.get(Reach.class);
        if (yosip$self() && reach.isEnabled()) cir.setReturnValue(Math.max(cir.getReturnValueD(), reach.entity.get()));
    }

    @Inject(method = "getBlockInteractionRange", at = @At("RETURN"), cancellable = true)
    private void yosip$blockReach(CallbackInfoReturnable<Double> cir) {
        Reach reach = ModuleManager.get(Reach.class);
        if (yosip$self() && reach.isEnabled()) cir.setReturnValue(Math.max(cir.getReturnValueD(), reach.block.get()));
    }

    @Inject(method = "getBlockBreakingSpeed", at = @At("RETURN"), cancellable = true)
    private void yosip$fastBreak(BlockState state, CallbackInfoReturnable<Float> cir) {
        FastBreak fast = ModuleManager.get(FastBreak.class);
        if (yosip$self() && fast.isEnabled()) cir.setReturnValue(cir.getReturnValueF() * fast.multiplier.f());
    }
}
