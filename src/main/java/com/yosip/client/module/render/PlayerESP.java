package com.yosip.client.module.render;

import com.yosip.client.core.FriendManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class PlayerESP extends Module {
    private final Setting.Mode style = mode("Style", "Both", "Outline", "Box", "Both");
    private final Setting.Color playerColor = color("Color", 0x8B5CF6);
    private final Setting.Color friendColor = color("Friend color", 0x22C55E);

    public PlayerESP() { super("PlayerESP", Category.RENDER, "Подсвечивает игроков сквозь стены"); }

    public boolean matches(Entity e) {
        return isEnabled() && e instanceof PlayerEntity p && p != mc.player && !p.isSpectator();
    }

    public boolean outline() { return !style.is("Box"); }
    public boolean box() { return !style.is("Outline"); }
    public int colorOf(Entity e) { return FriendManager.isFriend(e) ? friendColor.get() : playerColor.get(); }
}
