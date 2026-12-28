package com.yosip.client.module.misc;

import com.yosip.client.core.ConfigManager;
import com.yosip.client.core.FriendManager;
import com.yosip.client.util.Notifier;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class MiddleClickFriend extends Module {
    public MiddleClickFriend() { super("MiddleClickFriend", Category.MISC, "Добавляет в друзья средней кнопкой мыши"); }

    /** @return true when the click was consumed. */
    public boolean handlePick() {
        if (!isEnabled() || !(mc.crosshairTarget instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof PlayerEntity p)) return false;
        String name = p.getGameProfile().getName();
        boolean added = FriendManager.toggle(name);
        Notifier.push("Друзья", name + (added ? " добавлен" : " удалён"));
        ConfigManager.save();
        return true;
    }
}
