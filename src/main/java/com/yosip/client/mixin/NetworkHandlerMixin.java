package com.yosip.client.mixin;

import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.combat.Velocity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.s2c.play.ExplosionS2CPacket;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public class NetworkHandlerMixin {
    @Unique private Vec3d yosip$before;

    @Redirect(method = "onEntityVelocityUpdate", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;setVelocityClient(DDD)V"))
    private void yosip$velocity(Entity entity, double x, double y, double z) {
        Velocity velocity = ModuleManager.get(Velocity.class);
        if (velocity.isEnabled() && entity == MinecraftClient.getInstance().player) {
            Vec3d now = entity.getVelocity();
            double h = velocity.horizontal.get() / 100.0, v = velocity.vertical.get() / 100.0;
            x = now.x + (x - now.x) * h;
            y = now.y + (y - now.y) * v;
            z = now.z + (z - now.z) * h;
        }
        entity.setVelocityClient(x, y, z);
    }

    @Inject(method = "onExplosion", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/network/NetworkThreadUtils;forceMainThread(Lnet/minecraft/network/packet/Packet;Lnet/minecraft/network/listener/PacketListener;Lnet/minecraft/util/thread/ThreadExecutor;)V"))
    private void yosip$beforeExplosion(ExplosionS2CPacket packet, CallbackInfo ci) {
        var player = MinecraftClient.getInstance().player;
        yosip$before = player == null ? null : player.getVelocity();
    }

    @Inject(method = "onExplosion", at = @At("TAIL"))
    private void yosip$afterExplosion(ExplosionS2CPacket packet, CallbackInfo ci) {
        Velocity velocity = ModuleManager.get(Velocity.class);
        var player = MinecraftClient.getInstance().player;
        if (!velocity.isEnabled() || player == null || yosip$before == null) return;
        Vec3d delta = player.getVelocity().subtract(yosip$before);
        double h = velocity.horizontal.get() / 100.0, v = velocity.vertical.get() / 100.0;
        player.setVelocity(yosip$before.add(delta.x * h, delta.y * v, delta.z * h));
    }
}
