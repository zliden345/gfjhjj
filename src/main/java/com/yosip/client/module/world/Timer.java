package com.yosip.client.module.world;

import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class Timer extends Module {
    public final Setting.Num speed = num("Speed", 1.5, 0.1, 5.0, 0.1);

    public Timer() { super("Timer", Category.WORLD, "Меняет скорость игрового таймера"); }

    @Override public String suffix() { return "x" + speed.display(); }
}
