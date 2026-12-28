package com.yosip.client.module.movement;

import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class NoSlow extends Module {
    public final Setting.Bool items = bool("Items", true);
    public final Setting.Bool webs = bool("Cobwebs", true);
    public final Setting.Bool blocks = bool("Soul sand / honey", true);

    public NoSlow() { super("NoSlow", Category.MOVEMENT, "Убирает замедление"); }
}
