package com.yosip.client.module.misc;

import com.yosip.client.util.Notifier;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class Notifications extends Module {
    private final Setting.Num duration = num("Duration (s)", 2.5, 1, 8, 0.5);
    private final Setting.Bool toggles = bool("Module toggles", true);

    public Notifications() { super("Notifications", Category.MISC, "Всплывающие уведомления"); }

    public void apply() {
        Notifier.enabled = isEnabled();
        Notifier.toggles = toggles.get();
        Notifier.durationMs = (long) (duration.get() * 1000);
    }

    @Override protected void onEnable() { apply(); }
    @Override protected void onDisable() { apply(); }
    @Override public void onTick() { apply(); }
}
