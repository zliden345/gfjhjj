package com.yosip.client.module.combat;

import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.player.AutoEat;
import com.yosip.client.util.Targets;
import net.minecraft.entity.Entity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class TriggerBot extends Module {
    private final Setting.Num delay = num("Reaction (ticks)", 1, 0, 10, 1);
    private final Setting.Bool players = bool("Players", true);
    private final Setting.Bool mobs = bool("Hostiles", true);
    private final Setting.Bool animals = bool("Animals", false);
    private int held;

    public TriggerBot() { super("TriggerBot", Category.COMBAT, "Атакует цель под прицелом"); }

    @Override public void onTick() {
        if (mc.currentScreen != null || mc.player.isUsingItem() || ModuleManager.get(AutoEat.class).isEating()
                || ModuleManager.get(KillAura.class).target() != null
                || !(mc.crosshairTarget instanceof EntityHitResult hit)) {
            held = 0;
            return;
        }
        Entity e = hit.getEntity();
        if (!Targets.matches(e, players.get(), mobs.get(), animals.get(), false) || ++held <= delay.i()) return;
        if (mc.player.getAttackCooldownProgress(0.5f) < 1.0f || ModuleManager.get(Criticals.class).shouldHold()) return;
        mc.interactionManager.attackEntity(mc.player, e);
        mc.player.swingHand(Hand.MAIN_HAND);
    }
}
