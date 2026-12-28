package com.yosip.client.mixin;

import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.movement.NoSlow;
import com.yosip.client.module.render.ESP;
import com.yosip.client.module.render.ItemESP;
import com.yosip.client.module.render.PlayerESP;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityMixin {
    @Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true)
    private void yosip$color(CallbackInfoReturnable<Integer> cir) {
        Entity self = (Entity) (Object) this;
        if (!self.getWorld().isClient) return;
        ESP esp = ModuleManager.get(ESP.class);
        PlayerESP players = ModuleManager.get(PlayerESP.class);
        ItemESP items = ModuleManager.get(ItemESP.class);
        if (esp == null) return;
        if (players.matches(self)) cir.setReturnValue(players.colorOf(self));
        else if (esp.matches(self)) cir.setReturnValue(esp.colorOf(self));
        else if (items.matches(self)) cir.setReturnValue(items.itemColor.get());
    }

    @Inject(method = "slowMovement", at = @At("HEAD"), cancellable = true)
    private void yosip$noWeb(BlockState state, Vec3d multiplier, CallbackInfo ci) {
        NoSlow noSlow = ModuleManager.get(NoSlow.class);
        if ((Object) this == MinecraftClient.getInstance().player && noSlow.isEnabled() && noSlow.webs.get()
                && state.isOf(Blocks.COBWEB)) {
            ci.cancel();
        }
    }

    @Inject(method = "getVelocityMultiplier", at = @At("HEAD"), cancellable = true)
    private void yosip$noSoulSand(CallbackInfoReturnable<Float> cir) {
        NoSlow noSlow = ModuleManager.get(NoSlow.class);
        if (noSlow != null && (Object) this == MinecraftClient.getInstance().player
                && noSlow.isEnabled() && noSlow.blocks.get()) {
            cir.setReturnValue(1.0f);
        }
    }
}
