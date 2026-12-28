package com.yosip.client.module.render;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class ItemESP extends Module {
    private final Setting.Mode style = mode("Style", "Both", "Outline", "Box", "Both");
    public final Setting.Color itemColor = color("Color", 0xEAB308);
    public final Setting.Bool names = bool("Names", true);

    public ItemESP() { super("ItemESP", Category.RENDER, "Показывает лежащие предметы"); }

    public boolean matches(Entity e) { return isEnabled() && e instanceof ItemEntity; }
    public boolean outline() { return !style.is("Box"); }
    public boolean box() { return !style.is("Outline"); }
}
