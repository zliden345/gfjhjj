package com.yosip.client.module.render;

import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class NameTags extends Module {
    public final Setting.Bool health = bool("Health", true);
    public final Setting.Bool distance = bool("Distance", true);
    public final Setting.Bool armor = bool("Equipment", true);
    public final Setting.Bool mobs = bool("Mobs too", false);
    public final Setting.Num scale = num("Scale", 1.0, 0.6, 2.0, 0.1);

    public NameTags() { super("NameTags", Category.RENDER, "Расширенные подписи над игроками"); }
}
