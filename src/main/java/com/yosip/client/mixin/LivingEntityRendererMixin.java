package com.yosip.client.mixin;

import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.render.NameTags;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
    /** The vanilla label is hidden where NameTags draws its own. */
    @Inject(method = "hasLabel(Lnet/minecraft/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true)
    private void yosip$hideLabel(LivingEntity entity, double distance, CallbackInfoReturnable<Boolean> cir) {
        NameTags tags = ModuleManager.get(NameTags.class);
        if (tags.isEnabled() && entity != MinecraftClient.getInstance().player
                && (entity instanceof PlayerEntity || tags.mobs.get())) {
            cir.setReturnValue(false);
        }
    }
}
