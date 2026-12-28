package com.yosip.client.mixin;

import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.movement.NoSlow;
import com.yosip.client.util.Rotations;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public class ClientPlayerEntityMixin {
    @Unique private float yosip$yaw;
    @Unique private float yosip$pitch;
    @Unique private boolean yosip$swapped;

    @Inject(method = "sendMovementPackets", at = @At("HEAD"))
    private void yosip$applyRotation(CallbackInfo ci) {
        if (!Rotations.active()) return;
        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;
        yosip$yaw = self.getYaw();
        yosip$pitch = self.getPitch();
        self.setYaw(Rotations.yaw());
        self.setPitch(Rotations.pitch());
        yosip$swapped = true;
    }

    @Inject(method = "sendMovementPackets", at = @At("RETURN"))
    private void yosip$restoreRotation(CallbackInfo ci) {
        if (!yosip$swapped) return;
        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;
        self.setYaw(yosip$yaw);
        self.setPitch(yosip$pitch);
        yosip$swapped = false;
    }

    @Redirect(method = "tickMovement", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;isUsingItem()Z"))
    private boolean yosip$noItemSlow(ClientPlayerEntity self) {
        NoSlow noSlow = ModuleManager.get(NoSlow.class);
        if (noSlow.isEnabled() && noSlow.items.get()) return false;
        return self.isUsingItem();
    }
}
