package com.yosip.client.module.misc;

import com.yosip.client.util.DiscordIpc;
import com.yosip.client.util.Notifier;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class DiscordRPC extends Module {
    private final Setting.Text appId = add(new Setting.Text("Application ID", ""));
    private final Setting.Bool showServer = bool("Show server", false);
    private DiscordIpc ipc;
    private int timer;
    private long started;

    public DiscordRPC() { super("DiscordRPC", Category.MISC, "Статус «играет в Yosip Client» в Discord"); }

    @Override protected void onEnable() {
        timer = 0;
        started = System.currentTimeMillis() / 1000;
        if (!appId.get().matches("\\d{15,22}")) Notifier.push("DiscordRPC", "Укажите Application ID в настройках");
    }

    @Override protected void onDisable() {
        if (ipc != null) ipc.close();
        ipc = null;
    }

    @Override public void onTick() {
        if (timer-- > 0 || !appId.get().matches("\\d{15,22}")) return;
        timer = 300;
        if (ipc == null) ipc = new DiscordIpc(appId.get());
        var server = mc.getCurrentServerEntry();
        String state = server == null ? "Одиночная игра" : showServer.get() ? server.address : "Сетевая игра";
        ipc.update("Minecraft 1.21.4", state, started);
    }
}
