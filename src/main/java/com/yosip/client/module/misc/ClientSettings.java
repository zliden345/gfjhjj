package com.yosip.client.module.misc;

import org.lwjgl.glfw.GLFW;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class ClientSettings extends Module {
    public final Setting.Color accent = color("Accent color", 0x8B5CF6);
    public final Setting.Num opacity = num("Menu opacity", 0.94, 0.4, 1.0, 0.02);
    public final Setting.Num hudOpacity = num("HUD opacity", 0.75, 0.0, 1.0, 0.05);
    public final Setting.Num rounding = num("Corner radius", 8, 0, 14, 1);
    public final Setting.Bool animations = bool("Animations", true);
    public final Setting.Num animationSpeed = num("Animation speed", 1.0, 0.3, 3.0, 0.1).visibleWhen(animations::get);
    public final Setting.Bool customFont = bool("Custom font", true);
    public final Setting.Bool dim = bool("Dim background", true);
    public final Setting.Bool mainMenu = bool("Custom main menu", true);

    public ClientSettings() {
        super("ClientSettings", Category.MISC, "Внешний вид клиента. Клавиша здесь открывает меню");
        setKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
    }

    @Override public boolean isToggleable() { return false; }
}
