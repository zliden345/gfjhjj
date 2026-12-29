package com.yosip.client.module.render;

import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class ChinaHat extends Module {
    public final Setting.Color hatColor = color("Color", 0x8B5CF6);
    public final Setting.Num radius = num("Radius", 0.6, 0.3, 1.2, 0.05);
    public final Setting.Bool friends = bool("Friends too", true);

    public ChinaHat() { super("ChinaHat", Category.RENDER, "Конус над головой (видно от 3-го лица)"); }
}
