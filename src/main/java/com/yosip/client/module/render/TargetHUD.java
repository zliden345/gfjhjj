package com.yosip.client.module.render;

import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.combat.KillAura;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

public class TargetHUD extends Module {
    private LivingEntity last;
    private long seen;

    public TargetHUD() { super("TargetHUD", Category.RENDER, "Панель с здоровьем текущей цели"); }

    public void onAttack(Entity target) {
        if (target instanceof LivingEntity living) {
            last = living;
            seen = System.currentTimeMillis();
        }
    }

    /** The KillAura target, otherwise whoever was hit in the last three seconds. */
    public LivingEntity target() {
        if (!isEnabled() || mc.world == null) return null;
        if (ModuleManager.get(KillAura.class).target() instanceof LivingEntity aura) onAttack(aura);
        if (last == null || last.getWorld() != mc.world || last.isRemoved() || !last.isAlive()
                || System.currentTimeMillis() - seen > 3000) return null;
        return last;
    }
}
