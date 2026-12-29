package com.yosip.client.ui;

import com.yosip.client.YosipClient;
import com.yosip.client.account.Accounts;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;

/** Replaces the vanilla title screen. */
public class MainMenuScreen extends MenuScreen {
    public MainMenuScreen() { super("Yosip Client"); }

    @Override public boolean shouldCloseOnEsc() { return false; }

    @Override
    protected void content(DrawContext ctx) {
        float w = 180, x = (width - w) / 2f, y = height / 2f - 52;

        ctx.getMatrices().push();
        ctx.getMatrices().translate(width / 2f, y - 36, 0);
        ctx.getMatrices().scale(2.6f, 2.6f, 1);
        float first = Draw.boldWidth("Yosip"), all = first + Draw.boldWidth(" Client");
        Draw.bold(ctx, "Yosip", -all / 2, -5, Theme.argb(Theme.accent(), 1));
        Draw.bold(ctx, " Client", -all / 2 + first, -5, Theme.argb(Theme.TEXT, 1));
        ctx.getMatrices().pop();

        button(ctx, "single", "Одиночная игра", x, y, w, 24, false, () -> client.setScreen(new SelectWorldScreen(this)));
        button(ctx, "multi", "Сетевая игра", x, y + 28, w, 24, false, () -> client.setScreen(new MultiplayerScreen(this)));
        button(ctx, "accounts", "Аккаунты", x, y + 56, w, 24, false, () -> client.setScreen(new AccountScreen(this)));
        button(ctx, "options", "Настройки", x, y + 84, w / 2 - 2, 24, false, () -> client.setScreen(new OptionsScreen(this, client.options)));
        button(ctx, "quit", "Выход", x + w / 2 + 2, y + 84, w / 2 - 2, 24, false, () -> client.scheduleStop());

        String account = "Аккаунт: " + client.getSession().getUsername() + (Accounts.selected().isEmpty() ? "" : " (офлайн)");
        Draw.text(ctx, account, (width - Draw.width(account)) / 2f, y + 116, Theme.argb(Theme.MUTED, 1));
        Draw.text(ctx, "Yosip Client " + YosipClient.VERSION + " · Minecraft 1.21.4", 6, height - 14, Theme.argb(Theme.MUTED, 1));
        String legal = "Copyright Mojang AB. Do not distribute!";
        Draw.text(ctx, legal, width - Draw.width(legal) - 6, height - 14, Theme.argb(Theme.MUTED, 1));
    }
}
