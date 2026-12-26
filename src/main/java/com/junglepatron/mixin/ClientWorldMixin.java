package com.junglepatron.mixin;

import com.junglepatron.client.SunClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientWorld.class)
public abstract class ClientWorldMixin {
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void junglepatron$yellowSky(Vec3d camera, float tickDelta, CallbackInfoReturnable<Integer> cir) {
        if (SunClient.hot((ClientWorld) (Object) this)) cir.setReturnValue(0xFFFFCC33);
    }
}
