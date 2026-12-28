package com.yosip.client.module.render;

import com.yosip.client.util.Targets;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class ESP extends Module {
    private final Setting.Bool mobs = bool("Hostiles", true);
    private final Setting.Bool animals = bool("Animals", true);
    private final Setting.Mode style = mode("Style", "Outline", "Outline", "Box", "Both");
    private final Setting.Color mobColor = color("Hostile color", 0xEF4444);
    private final Setting.Color animalColor = color("Animal color", 0x22C55E);

    public ESP() { super("ESP", Category.RENDER, "Подсвечивает мобов сквозь стены"); }

    public boolean matches(Entity e) {
        return isEnabled() && !(e instanceof PlayerEntity)
                && Targets.matches(e, false, mobs.get(), animals.get(), true);
    }

    public boolean outline() { return !style.is("Box"); }
    public boolean box() { return !style.is("Outline"); }

    public int colorOf(Entity e) {
        return e instanceof net.minecraft.entity.mob.Monster ? mobColor.get() : animalColor.get();
    }
}
