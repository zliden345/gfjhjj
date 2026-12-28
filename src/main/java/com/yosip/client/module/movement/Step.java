package com.yosip.client.module.movement;

import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class Step extends Module {
    public final Setting.Num height = num("Height", 1.0, 0.6, 2.5, 0.1);

    public Step() { super("Step", Category.MOVEMENT, "Поднимается на блоки без прыжка"); }

    @Override public String suffix() { return height.display(); }
}
