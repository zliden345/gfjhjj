package com.yosip.client.module.render;

import com.yosip.client.core.FriendManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class Tracers extends Module {
    private final Setting.Bool players = bool("Players", true);
    private final Setting.Bool mobs = bool("Hostiles", false);
    private final Setting.Bool animals = bool("Animals", false);
    private final Setting.Bool items = bool("Items", false);
    private final Setting.Color lineColor = color("Color", 0x3B82F6);

    public Tracers() { super("Tracers", Category.RENDER, "Линии от прицела к сущностям"); }

    public boolean matches(Entity e) {
        if (e == mc.player) return false;
        if (e instanceof PlayerEntity p) return players.get() && !p.isSpectator();
        if (e instanceof Monster) return mobs.get();
        if (e instanceof PassiveEntity) return animals.get();
        return e instanceof ItemEntity && items.get();
    }

    public int colorOf(Entity e) { return FriendManager.isFriend(e) ? 0x22C55E : lineColor.get(); }
}
