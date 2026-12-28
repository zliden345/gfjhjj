package com.yosip.client.module.combat;

import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.player.AutoEat;
import com.yosip.client.util.Rotations;
import com.yosip.client.util.Targets;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import java.util.Comparator;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class KillAura extends Module {
    private final Setting.Num range = num("Range", 3.0, 2.0, 6.0, 0.1);
    private final Setting.Num fov = num("FOV", 360, 30, 360, 5);
    private final Setting.Mode priority = mode("Priority", "Distance", "Distance", "Health", "Angle");
    private final Setting.Mode rotation = mode("Rotation", "Silent", "Silent", "Visible", "None");
    private final Setting.Bool cooldown = bool("Attack cooldown", true);
    private final Setting.Num delay = num("Delay (ticks)", 10, 1, 20, 1).visibleWhen(() -> !cooldown.get());
    private final Setting.Bool players = bool("Players", true);
    private final Setting.Bool mobs = bool("Hostiles", true);
    private final Setting.Bool animals = bool("Animals", false);
    private final Setting.Bool invisible = bool("Invisibles", false);
    private final Setting.Bool walls = bool("Through walls", false);
    private Entity target;
    private int wait;

    public KillAura() { super("KillAura", Category.COMBAT, "Автоматическая атака выбранных целей"); }

    public Entity target() { return isEnabled() ? target : null; }

    @Override public String suffix() { return priority.get(); }

    @Override protected void onDisable() { target = null; }

    @Override public void onTick() {
        if (wait > 0) wait--;
        target = null;
        if (mc.player.isSpectator() || mc.player.isDead() || mc.currentScreen != null) return;
        if (ModuleManager.get(AutoEat.class).isEating() || mc.player.isUsingItem()) return;
        Comparator<Entity> order = switch (priority.get()) {
            case "Health" -> Comparator.comparingDouble(e -> ((LivingEntity) e).getHealth());
            case "Angle" -> Comparator.comparingDouble(Targets::angleTo);
            default -> Comparator.comparingDouble(Targets::reachDistance);
        };
        double best = range.get();
        java.util.List<Entity> found = new java.util.ArrayList<>();
        for (Entity e : mc.world.getEntities()) {
            if (!Targets.matches(e, players.get(), mobs.get(), animals.get(), invisible.get())) continue;
            if (Targets.reachDistance(e) > best) continue;
            if (fov.get() < 360 && Targets.angleTo(e) > fov.get() / 2) continue;
            if (!walls.get() && !mc.player.canSee(e)) continue;
            found.add(e);
        }
        target = found.stream().min(order).orElse(null);
        if (target == null) return;
        if (!rotation.is("None")) {
            float[] r = Rotations.lookAt(target.getBoundingBox().getCenter());
            if (!Rotations.request(r[0], r[1], Rotations.COMBAT, rotation.is("Silent"))) return;
        }
        boolean ready = cooldown.get() ? mc.player.getAttackCooldownProgress(0.5f) >= 1.0f : wait == 0;
        if (!ready || ModuleManager.get(Criticals.class).shouldHold()) return;
        mc.interactionManager.attackEntity(mc.player, target);
        mc.player.swingHand(Hand.MAIN_HAND);
        wait = delay.i();
    }
}
