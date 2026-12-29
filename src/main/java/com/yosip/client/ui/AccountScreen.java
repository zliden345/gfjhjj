package com.yosip.client.ui;

import com.yosip.client.account.Accounts;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class AccountScreen extends MenuScreen {
    private final Screen parent;
    private String input = "", message = "";
    private int scroll;

    public AccountScreen(Screen parent) {
        super("Аккаунты");
        this.parent = parent;
    }

    @Override
    protected void content(DrawContext ctx) {
        float w = Math.min(240, width - 20), x = (width - w) / 2f;
        Draw.bold(ctx, "Аккаунты", x + (w - Draw.boldWidth("Аккаунты")) / 2f, 14, Theme.argb(Theme.TEXT, 1));

        Draw.rect(ctx, x, 30, w - 66, 20, 6, Theme.argb(Theme.HOVER, 0.95f));
        boolean blink = System.currentTimeMillis() / 500 % 2 == 0;
        Draw.text(ctx, input.isEmpty() ? "Введите ник…" : input + (blink ? "_" : ""), x + 7, 36,
                Theme.argb(input.isEmpty() ? Theme.MUTED : Theme.TEXT, 1));
        button(ctx, "add", "Добавить", x + w - 62, 30, 62, 20, false, this::add);
        Draw.text(ctx, message.isEmpty() ? "Офлайн-ник: 3–16 символов, A–Z, 0–9 и _" : message, x, 55,
                Theme.argb(message.isEmpty() ? Theme.MUTED : 0xF87171, 1));

        float y = 68;
        button(ctx, "launcher", "Лаунчер: " + Accounts.launcherName(), x, y, w, 20, Accounts.selected().isEmpty(), () -> Accounts.use(""));
        y += 23;
        List<String> names = Accounts.names();
        int fit = Math.max(1, (int) ((height - 40 - y) / 23));
        scroll = Math.max(0, Math.min(scroll, names.size() - fit));
        for (int i = scroll; i < Math.min(names.size(), scroll + fit); i++) {
            String name = names.get(i);
            button(ctx, "a" + name, name, x, y, w - 24, 20, name.equals(Accounts.selected()), () -> Accounts.use(name));
            button(ctx, "r" + name, "×", x + w - 20, y, 20, 20, false, () -> Accounts.remove(name));
            y += 23;
        }
        button(ctx, "back", "Назад", x, height - 30, w, 20, false, this::close);
    }

    private void add() {
        if (Accounts.add(input)) {
            input = "";
            message = "";
        } else {
            message = Accounts.valid(input) ? "Такой аккаунт уже есть" : "Неподходящий ник";
        }
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (input.length() < 16 && (chr == '_' || chr < 128 && Character.isLetterOrDigit(chr))) {
            input += chr;
            message = "";
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_BACKSPACE && !input.isEmpty()) {
            input = input.substring(0, input.length() - 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER) {
            add();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scroll -= (int) Math.signum(vertical);
        return true;
    }

    @Override
    public void close() { client.setScreen(parent); }
}
