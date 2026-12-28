package com.yosip.client.core;

import com.yosip.client.util.Notifier;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public abstract class Module {
    protected static final MinecraftClient mc = MinecraftClient.getInstance();

    public final String name;
    public final String description;
    public final Category category;
    public final List<Setting<?>> settings = new ArrayList<>();
    private boolean enabled;
    private int key = GLFW.GLFW_KEY_UNKNOWN;
    /** Slide animation of the toggle switch, owned by the GUI. */
    public float anim;

    protected Module(String name, Category category, String description) {
        this.name = name;
        this.category = category;
        this.description = description;
    }

    protected <S extends Setting<?>> S add(S setting) {
        settings.add(setting);
        return setting;
    }

    protected Setting.Bool bool(String n, boolean v) { return add(new Setting.Bool(n, v)); }
    protected Setting.Num num(String n, double v, double min, double max, double step) { return add(new Setting.Num(n, v, min, max, step)); }
    protected Setting.Mode mode(String n, String v, String... modes) { return add(new Setting.Mode(n, v, modes)); }
    protected Setting.Color color(String n, int v) { return add(new Setting.Color(n, v)); }

    public boolean isEnabled() { return enabled; }
    /** Settings-only modules have no on/off state. */
    public boolean isToggleable() { return true; }
    public int getKey() { return key; }
    public void setKey(int key) { this.key = key; }

    public void toggle() { setEnabled(!enabled); }

    public void setEnabled(boolean state) {
        if (!isToggleable() || state == enabled) return;
        enabled = state;
        if (state) onEnable();
        else onDisable();
        Notifier.moduleToggled(this);
    }

    /** Extra text shown next to the name in the module list. */
    public String suffix() { return null; }

    protected void onEnable() {}
    protected void onDisable() {}
    /** Called at the start of every client tick while enabled and in a world. */
    public void onTick() {}

    protected boolean inGame() { return mc.player != null && mc.world != null && mc.interactionManager != null; }
}
