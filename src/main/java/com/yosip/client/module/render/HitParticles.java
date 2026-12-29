package com.yosip.client.module.render;

import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.SimpleParticleType;

public class HitParticles extends Module {
    private final Setting.Mode type = mode("Type", "Sparks", "Sparks", "Magic", "Hearts", "Flame");
    private final Setting.Num amount = num("Amount", 15, 5, 50, 5);

    public HitParticles() { super("HitParticles", Category.RENDER, "Частицы при ударе по цели"); }

    public void onAttack(Entity target) {
        if (!isEnabled() || mc.world == null) return;
        SimpleParticleType particle = switch (type.get()) {
            case "Magic" -> ParticleTypes.ENCHANTED_HIT;
            case "Hearts" -> ParticleTypes.HEART;
            case "Flame" -> ParticleTypes.FLAME;
            default -> ParticleTypes.CRIT;
        };
        var random = mc.world.random;
        for (int i = 0; i < amount.i(); i++) {
            mc.world.addParticle(particle, target.getParticleX(0.6), target.getRandomBodyY(), target.getParticleZ(0.6),
                    random.nextGaussian() * 0.15, random.nextGaussian() * 0.15, random.nextGaussian() * 0.15);
        }
    }
}
