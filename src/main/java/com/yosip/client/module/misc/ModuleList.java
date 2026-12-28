package com.yosip.client.module.misc;

import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class ModuleList extends Module {
    public final Setting.Mode sort = mode("Sort", "Length", "Length", "Name", "Category");
    public final Setting.Bool suffix = bool("Show modes", true);
    public final Setting.Bool background = bool("Background", true);

    public ModuleList() { super("ModuleList", Category.MISC, "Список активных модулей на экране"); }
}
