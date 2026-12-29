package com.yosip.client.mixin;

import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.combat.Criticals;
import com.yosip.client.module.render.HitParticles;
import com.yosip.client.module.render.TargetHUD;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public class InteractionManagerMixin {
    @Inject(method = "attackEntity", at = @At("HEAD"))
    private void yosip$critical(PlayerEntity player, Entity target, CallbackInfo ci) {
        ModuleManager.get(Criticals.class).beforeAttack(target);
        ModuleManager.get(TargetHUD.class).onAttack(target);
        ModuleManager.get(HitParticles.class).onAttack(target);
    }
}
