package com.yosip.client.module.combat;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class Criticals extends Module {
    private final Setting.Mode mode = mode("Mode", "Packet", "Packet", "Jump");

    public Criticals() { super("Criticals", Category.COMBAT, "Делает атаки критическими"); }

    @Override public String suffix() { return mode.get(); }

    private boolean canCrit() {
        return mc.player != null && !mc.player.isTouchingWater() && !mc.player.isInLava()
                && !mc.player.isClimbing() && !mc.player.hasVehicle() && !mc.player.getAbilities().flying;
    }

    /** Jump mode: tells the attacking modules to wait until the player is falling. */
    public boolean shouldHold() {
        if (!isEnabled() || !mode.is("Jump") || !canCrit()) return false;
        if (mc.player.isOnGround()) {
            mc.player.jump();
            return true;
        }
        // The client player never accumulates fallDistance, so falling is read from the velocity.
        return mc.player.getVelocity().y > -0.1;
    }

    /** Packet mode: a tiny server side hop right before the hit. */
    public void beforeAttack(Entity target) {
        if (!isEnabled() || !(target instanceof LivingEntity) || !canCrit()) return;
        // The server gives no critical hit to a sprinting player, so sprint is dropped for this hit.
        if (mc.player.isSprinting()) {
            mc.player.setSprinting(false);
            mc.getNetworkHandler().sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.STOP_SPRINTING));
        }
        if (!mode.is("Packet") || !mc.player.isOnGround()) return;
        double x = mc.player.getX(), y = mc.player.getY(), z = mc.player.getZ();
        send(x, y + 0.0625, z);
        send(x, y, z);
    }

    private void send(double x, double y, double z) {
        mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(x, y, z, false, false));
    }
}
