package com.yosip.client.ui;

import com.yosip.client.core.Category;
import com.yosip.client.core.ConfigManager;
import com.yosip.client.core.FriendManager;
import com.yosip.client.core.Module;
import com.yosip.client.core.ModuleManager;
import com.yosip.client.core.Setting;
import com.yosip.client.module.misc.ClientSettings;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntConsumer;

/** Categories on the left, modules in the middle, settings of the selected module on the right. */
public class ClickGuiScreen extends Screen {
    private static Category category = Category.COMBAT;
    private static Module selected;
    private static boolean configs;

    private record Zone(float x, float y, float w, float h, IntConsumer action) {
        boolean has(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private final List<Zone> zones = new ArrayList<>();
    private final Map<String, Float> hover = new HashMap<>();
    private String search = "", profileName = "";
    private boolean searching, naming;
    private Setting.Text editing;
    private Module binding;
    private Setting.Num dragging;
    private float dragX, dragW;
    private float listScroll, settingScroll, listMax, settingMax;
    private float open, seconds;
    private long lastFrame = System.nanoTime();
    private int px, py, pw, ph, sideW, listW, mouseX, mouseY;

    public ClickGuiScreen() {
        super(Text.literal("Yosip Client"));
        if (selected == null) selected = ModuleManager.in(Category.COMBAT).getFirst();
    }

    public boolean isTyping() { return searching || naming || editing != null || binding != null; }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        if (Theme.settings().dim.get()) ctx.fill(0, 0, width, height, Theme.argb(0x000000, 0.45f * open));
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        long now = System.nanoTime();
        seconds = (now - lastFrame) / 1e9f;
        lastFrame = now;
        open = Theme.approach(open, 1f, seconds);
        mouseX = mx;
        mouseY = my;
        super.render(ctx, mx, my, delta);
        zones.clear();

        pw = Math.min(520, width - 16);
        ph = Math.min(320, height - 16);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        sideW = pw < 420 ? 86 : 104;
        listW = (pw - sideW) * 45 / 100;

        ctx.getMatrices().push();
        float scale = 0.92f + 0.08f * open;
        ctx.getMatrices().translate(width / 2f, height / 2f, 0);
        ctx.getMatrices().scale(scale, scale, 1);
        ctx.getMatrices().translate(-width / 2f, -height / 2f, 0);

        float radius = Theme.settings().rounding.f();
        float alpha = Theme.settings().opacity.f() * open;
        Draw.rect(ctx, px - 1, py - 1, pw + 2, ph + 2, radius + 1, Theme.argb(Theme.accent(), 0.35f * open));
        Draw.rect(ctx, px, py, pw, ph, radius, Theme.argb(Theme.BACKGROUND, alpha));
        Draw.rect(ctx, px + 4, py + 4, sideW - 6, ph - 8, radius - 2, Theme.argb(Theme.PANEL, alpha));

        sidebar(ctx);
        if (configs) {
            profiles(ctx);
        } else {
            modules(ctx);
            settings(ctx);
        }
        ctx.getMatrices().pop();
    }

    private int text(int rgb) { return Theme.argb(rgb, open); }

    /** Hover animation value 0..1 for a row. */
    private float hovered(String id, float x, float y, float w, float h) {
        boolean over = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        float v = Theme.approach(hover.getOrDefault(id, 0f), over ? 1f : 0f, seconds);
        hover.put(id, v);
        return v;
    }

    private void zone(float x, float y, float w, float h, IntConsumer action) { zones.add(new Zone(x, y, w, h, action)); }

    private void button(DrawContext ctx, String id, String label, float x, float y, float w, boolean active, IntConsumer action) {
        float h = hovered(id, x, y, w, 16);
        int back = active ? Theme.mix(Theme.CARD, Theme.accent(), 0.45f) : Theme.mix(Theme.CARD, Theme.HOVER, h);
        Draw.rect(ctx, x, y, w, 16, 5, text(back));
        Draw.text(ctx, label, x + (w - Draw.width(label)) / 2f, y + 4, text(Theme.TEXT));
        zone(x, y, w, 16, action);
    }

    private void sidebar(DrawContext ctx) {
        int x = px + 8, w = sideW - 14;
        Draw.bold(ctx, "Yosip", x + 4, py + 12, text(Theme.accent()));
        Draw.bold(ctx, "Client", x + 4 + Draw.boldWidth("Yosip "), py + 12, text(Theme.TEXT));
        int y = py + 30;
        for (Category c : Category.values()) {
            boolean active = !configs && category == c && search.isEmpty();
            float h = hovered("cat" + c, x, y, w, 20);
            if (active || h > 0) {
                Draw.rect(ctx, x, y, w, 20, 5, Theme.argb(active ? Theme.accent() : Theme.HOVER, (active ? 0.22f : 0.8f * h) * open));
            }
            if (active) Draw.rect(ctx, x + 2, y + 5, 2, 10, 1, text(Theme.accent()));
            Draw.text(ctx, c.title, x + 9 + h * 2, y + 6, text(active ? Theme.TEXT : Theme.MUTED));
            long on = ModuleManager.in(c).stream().filter(Module::isEnabled).count();
            if (on > 0) Draw.text(ctx, String.valueOf(on), x + w - 6 - Draw.width(String.valueOf(on)), y + 6, text(Theme.accent()));
            zone(x, y, w, 20, b -> {
                category = c;
                configs = false;
                search = "";
                listScroll = settingScroll = 0;
                selected = ModuleManager.in(c).getFirst();
            });
            y += ph < 260 ? 21 : 24;
        }
        button(ctx, "configs", "Configs", x, py + ph - 46, w, configs, b -> configs = true);
        button(ctx, "hud", "HUD editor", x, py + ph - 26, w, false, b -> client.setScreen(new HudEditorScreen()));
    }

    private List<Module> shown() {
        if (search.isEmpty()) return ModuleManager.in(category);
        String q = search.toLowerCase(Locale.ROOT);
        return ModuleManager.all().stream().filter(m -> m.name.toLowerCase(Locale.ROOT).contains(q)
                || m.description.toLowerCase(Locale.ROOT).contains(q)).toList();
    }

    private void modules(DrawContext ctx) {
        int x = px + sideW + 4, w = listW - 6, top = py + 28, bottom = py + ph - 6;
        Draw.rect(ctx, x, py + 6, w, 17, 6, text(searching ? Theme.HOVER : Theme.CARD));
        String shownText = search.isEmpty() && !searching ? "Поиск модулей…" : search + (searching && blink() ? "_" : "");
        Draw.text(ctx, Draw.trim(shownText, w - 14), x + 7, py + 11, text(search.isEmpty() && !searching ? Theme.MUTED : Theme.TEXT));
        zone(x, py + 6, w, 17, b -> searching = true);

        List<Module> list = shown();
        listMax = Math.max(0, list.size() * 26 - (bottom - top));
        listScroll = Math.min(listScroll, listMax);
        ctx.enableScissor(x, top, x + w, bottom);
        float y = top - listScroll;
        for (Module m : list) {
            if (y + 24 > top && y < bottom) row(ctx, m, x, y, w, top, bottom);
            y += 26;
        }
        if (list.isEmpty()) Draw.text(ctx, "Ничего не найдено", x + 8, top + 6, text(Theme.MUTED));
        ctx.disableScissor();
    }

    private void row(DrawContext ctx, Module m, int x, float y, int w, int top, int bottom) {
        float h = mouseY >= top && mouseY < bottom ? hovered(m.name, x, y, w, 24) : 0;
        boolean current = m == selected;
        m.anim = Theme.approach(m.anim, m.isEnabled() ? 1f : 0f, seconds);
        Draw.rect(ctx, x, y, w, 24, 6, text(Theme.mix(current ? Theme.HOVER : Theme.CARD, Theme.HOVER, h)));
        if (current) Draw.rect(ctx, x, y + 6, 2, 12, 1, text(Theme.accent()));
        Draw.text(ctx, m.name, x + 9 + h * 2, y + 8, text(Theme.mix(Theme.MUTED, Theme.TEXT, Math.max(m.anim, h))));
        float zy = Math.max(y, top), zh = Math.min(y + 24, bottom) - zy;
        zone(x, zy, w, zh, b -> {
            if (selected != m) settingScroll = 0;
            selected = m;
            if (b == 1) m.toggle();
            if (b == 2) binding = m;
        });
        if (m.getKey() != GLFW.GLFW_KEY_UNKNOWN) {
            String key = keyName(m.getKey());
            Draw.text(ctx, key, x + w - 36 - Draw.width(key), y + 8, text(Theme.MUTED));
        }
        if (m.isToggleable()) {
            toggle(ctx, x + w - 30, y + 6, m.anim);
            zone(x + w - 34, zy, 34, zh, b -> m.toggle());
        }
    }

    private void toggle(DrawContext ctx, float x, float y, float on) {
        Draw.rect(ctx, x, y, 22, 12, 6, text(Theme.mix(Theme.TRACK, Theme.accent(), on)));
        Draw.rect(ctx, x + 2 + on * 10, y + 2, 8, 8, 4, text(0xFFFFFF));
    }

    private void settings(DrawContext ctx) {
        int x = px + sideW + listW + 2, w = pw - sideW - listW - 8;
        Module m = selected;
        Draw.rect(ctx, x, py + 6, w, ph - 12, 7, Theme.argb(Theme.PANEL, Theme.settings().opacity.f() * open));
        Draw.bold(ctx, m.name, x + 9, py + 13, text(Theme.TEXT));
        float y = py + 25;
        for (String line : wrap(m.description, w - 18)) {
            Draw.text(ctx, line, x + 9, y, text(Theme.MUTED));
            y += 10;
        }
        String key = binding == m ? "Нажмите клавишу…" : "Клавиша: " + (m.getKey() == GLFW.GLFW_KEY_UNKNOWN ? "нет" : keyName(m.getKey()));
        button(ctx, "bind", key, x + 8, y + 3, w - 16, binding == m, b -> {
            if (b == 1) {
                if (!(m instanceof ClientSettings)) m.setKey(GLFW.GLFW_KEY_UNKNOWN);
            } else {
                binding = m;
            }
        });

        int top = (int) y + 24, bottom = py + ph - 10;
        ctx.enableScissor(x, top, x + w, bottom);
        int firstZone = zones.size();
        float sy = top - settingScroll;
        for (Setting<?> s : m.settings) {
            if (s.isVisible()) sy += setting(ctx, s, x + 9, sy, w - 18);
        }
        if (m instanceof com.yosip.client.module.misc.MiddleClickFriend) {
            Draw.text(ctx, "Друзья:", x + 9, sy + 2, text(Theme.TEXT));
            sy += 13;
            for (String friend : List.copyOf(FriendManager.all())) {
                button(ctx, "friend" + friend, friend + "  ×", x + 9, sy, w - 18, false, b -> FriendManager.toggle(friend));
                sy += 18;
            }
        }
        if (!m.settings.isEmpty()) {
            button(ctx, "reset", "Сбросить настройки", x + 9, sy + 2, w - 18, false, b -> m.settings.forEach(Setting::reset));
            sy += 22;
        }
        ctx.disableScissor();
        // Rows scrolled out of view must not receive clicks.
        for (int i = zones.size() - 1; i >= firstZone; i--) {
            Zone z = zones.get(i);
            if (z.y() < top - 2 || z.y() + z.h() > bottom + 2) zones.remove(i);
        }
        settingMax = Math.max(0, sy + settingScroll - bottom);
        settingScroll = Math.min(settingScroll, settingMax);
    }

    private float setting(DrawContext ctx, Setting<?> s, int x, float y, int w) {
        switch (s) {
            case Setting.Bool b -> {
                float a = Theme.approach(hover.getOrDefault("b" + selected.name + s.name, b.get() ? 1f : 0f), b.get() ? 1f : 0f, seconds);
                hover.put("b" + selected.name + s.name, a);
                Draw.text(ctx, Draw.trim(s.name, w - 28), x, y + 4, text(Theme.TEXT));
                toggle(ctx, x + w - 22, y + 2, a);
                zone(x, y, w, 16, i -> b.set(!b.get()));
                return 18;
            }
            case Setting.Num n -> {
                String value = n.display();
                Draw.text(ctx, Draw.trim(s.name, w - Draw.width(value) - 6), x, y + 2, text(Theme.TEXT));
                Draw.text(ctx, value, x + w - Draw.width(value), y + 2, text(Theme.accent()));
                float t = (float) ((n.get() - n.min) / (n.max - n.min));
                Draw.rect(ctx, x, y + 14, w, 3, 1.5f, text(Theme.TRACK));
                Draw.rect(ctx, x, y + 14, w * t, 3, 1.5f, text(Theme.accent()));
                Draw.rect(ctx, x + w * t - 3.5f, y + 12, 7, 7, 3.5f, text(0xFFFFFF));
                zone(x - 3, y + 9, w + 6, 13, i -> {
                    dragging = n;
                    dragX = x;
                    dragW = w;
                    drag(mouseX);
                });
                return 24;
            }
            case Setting.Mode mode -> {
                Draw.text(ctx, s.name, x, y + 4, text(Theme.TEXT));
                float bw = Math.max(48, Draw.width(mode.get()) + 14);
                button(ctx, "m" + s.name, mode.get(), x + w - bw, y, bw, false, i -> mode.cycle(i == 1 ? -1 : 1));
                return 19;
            }
            case Setting.Color color -> {
                Draw.text(ctx, s.name, x, y + 2, text(Theme.TEXT));
                float step = (float) w / Setting.Color.PALETTE.length;
                float size = Math.min(10, step - 2);
                for (int i = 0; i < Setting.Color.PALETTE.length; i++) {
                    int rgb = Setting.Color.PALETTE[i];
                    float cx = x + i * step;
                    if (color.get() == rgb) Draw.rect(ctx, cx - 1.5f, y + 11.5f, size + 3, size + 3, (size + 3) / 2, text(0xFFFFFF));
                    Draw.rect(ctx, cx, y + 13, size, size, size / 2, text(rgb));
                    zone(cx, y + 12, step, size + 3, k -> color.set(rgb));
                }
                return 28;
            }
            case Setting.Text t -> {
                Draw.text(ctx, s.name, x, y + 2, text(Theme.TEXT));
                Draw.rect(ctx, x, y + 12, w, 15, 4, text(editing == t ? Theme.HOVER : Theme.CARD));
                String v = t.get();
                while (!v.isEmpty() && Draw.width(v) > w - 16) v = v.substring(1);
                Draw.text(ctx, v + (editing == t && blink() ? "_" : ""), x + 5, y + 15, text(Theme.TEXT));
                zone(x, y + 12, w, 15, i -> editing = t);
                return 31;
            }
            default -> {
                return 0;
            }
        }
    }

    private void profiles(DrawContext ctx) {
        int x = px + sideW + 6, w = listW - 8;
        Draw.bold(ctx, "Конфигурации", x + 2, py + 12, text(Theme.TEXT));
        float y = py + 28;
        for (String name : ConfigManager.list()) {
            if (y + 20 > py + ph - 6) break;
            boolean active = name.equals(ConfigManager.current());
            button(ctx, "p" + name, name, x, y, w - 20, active, i -> {
                ConfigManager.save();
                ConfigManager.load(name);
            });
            if (!name.equals("default")) button(ctx, "d" + name, "×", x + w - 17, y, 17, false, i -> ConfigManager.delete(name));
            y += 19;
        }
        int rx = px + sideW + listW + 4, rw = pw - sideW - listW - 10;
        Draw.text(ctx, "Новый конфиг", rx + 4, py + 12, text(Theme.TEXT));
        Draw.rect(ctx, rx, py + 26, rw, 17, 5, text(naming ? Theme.HOVER : Theme.CARD));
        String shownName = profileName.isEmpty() && !naming ? "имя…" : profileName + (naming && blink() ? "_" : "");
        Draw.text(ctx, shownName, rx + 6, py + 31, text(profileName.isEmpty() && !naming ? Theme.MUTED : Theme.TEXT));
        zone(rx, py + 26, rw, 17, i -> naming = true);
        button(ctx, "saveas", "Сохранить как новый", rx, py + 48, rw, false, i -> saveAs());
        button(ctx, "savecur", "Сохранить «" + ConfigManager.current() + "»", rx, py + 68, rw, false, i -> ConfigManager.save());
        int hy = py + 94;
        for (String line : wrap("Настройки, бинды, HUD и друзья лежат в config/yosip/profiles в формате JSON и сохраняются сами при закрытии меню.", rw - 8)) {
            Draw.text(ctx, line, rx + 4, hy, text(Theme.MUTED));
            hy += 10;
        }
    }

    private void saveAs() {
        String name = ConfigManager.sanitize(profileName);
        if (name.isEmpty()) return;
        ConfigManager.save(name);
        profileName = "";
        naming = false;
    }

    private List<String> wrap(String s, int max) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : s.split(" ")) {
            if (!line.isEmpty() && Draw.width(line + " " + word) > max) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (!line.isEmpty()) line.append(' ');
            line.append(word);
        }
        lines.add(line.toString());
        return lines;
    }

    private static boolean blink() { return System.currentTimeMillis() / 500 % 2 == 0; }

    static String keyName(int key) {
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) return "RShift";
        String name = InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
        return name.length() > 10 ? name.substring(0, 10) : name;
    }

    private void drag(double mx) {
        if (dragging == null) return;
        double t = Math.max(0, Math.min(1, (mx - dragX) / dragW));
        dragging.set(dragging.min + t * (dragging.max - dragging.min));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        searching = naming = false;
        editing = null;
        binding = null;
        // Later zones are drawn on top, so they win.
        for (int i = zones.size() - 1; i >= 0; i--) {
            Zone z = zones.get(i);
            if (z.has(mx, my)) {
                z.action().accept(button);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        drag(mx);
        return dragging != null;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        float amount = (float) -vertical * 20;
        if (mx >= px + sideW + listW) settingScroll = Math.max(0, Math.min(settingMax, settingScroll + amount));
        else listScroll = Math.max(0, Math.min(listMax, listScroll + amount));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (binding != null) {
            boolean clear = key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE;
            // The menu module must always keep a key.
            if (clear && !(binding instanceof ClientSettings)) binding.setKey(GLFW.GLFW_KEY_UNKNOWN);
            else if (!clear) binding.setKey(key);
            binding = null;
            return true;
        }
        if (searching || naming || editing != null) {
            if (key == GLFW.GLFW_KEY_BACKSPACE) {
                if (searching && !search.isEmpty()) search = search.substring(0, search.length() - 1);
                if (naming && !profileName.isEmpty()) profileName = profileName.substring(0, profileName.length() - 1);
                if (editing != null && !editing.get().isEmpty()) editing.set(editing.get().substring(0, editing.get().length() - 1));
            } else if (key == GLFW.GLFW_KEY_ENTER && naming) {
                saveAs();
            } else if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) {
                if (searching) search = "";
                searching = naming = false;
                editing = null;
            } else if (editing != null && key == GLFW.GLFW_KEY_V && hasControlDown()) {
                editing.set(editing.get() + client.keyboard.getClipboard().trim());
            }
            return true;
        }
        if (key == Theme.settings().getKey()) {
            close();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (chr < ' ') return false;
        if (searching && search.length() < 24) {
            search += chr;
            listScroll = 0;
            List<Module> found = shown();
            if (!found.isEmpty()) selected = found.getFirst();
        } else if (naming && profileName.length() < 24) {
            profileName += chr;
        } else if (editing != null && editing.get().length() < 64) {
            editing.set(editing.get() + chr);
        }
        return isTyping();
    }

    @Override
    public void removed() {
        ConfigManager.save();
    }
}
