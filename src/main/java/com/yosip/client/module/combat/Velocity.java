package com.yosip.client.module.combat;

import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class Velocity extends Module {
    public final Setting.Num horizontal = num("Horizontal %", 0, 0, 100, 5);
    public final Setting.Num vertical = num("Vertical %", 0, 0, 100, 5);

    public Velocity() { super("Velocity", Category.COMBAT, "Настраивает отбрасывание от ударов и взрывов"); }

    @Override public String suffix() { return horizontal.i() + "% " + vertical.i() + "%"; }
}
