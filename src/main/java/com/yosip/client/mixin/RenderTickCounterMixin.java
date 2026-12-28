package com.yosip.client.mixin;

import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.world.Timer;
import it.unimi.dsi.fastutil.floats.FloatUnaryOperator;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(RenderTickCounter.Dynamic.class)
public class RenderTickCounterMixin {
    @Redirect(method = "beginRenderTick(J)I", at = @At(value = "INVOKE", remap = false,
            target = "Lit/unimi/dsi/fastutil/floats/FloatUnaryOperator;apply(F)F"))
    private float yosip$timer(FloatUnaryOperator operator, float tickTime) {
        float millis = operator.apply(tickTime);
        Timer timer = ModuleManager.get(Timer.class);
        if (timer != null && timer.isEnabled() && MinecraftClient.getInstance().world != null) {
            return millis / timer.speed.f();
        }
        return millis;
    }
}
