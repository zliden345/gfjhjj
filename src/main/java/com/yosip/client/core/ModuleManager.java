package com.yosip.client.core;

import com.yosip.client.module.combat.*;
import com.yosip.client.module.misc.*;
import com.yosip.client.module.movement.*;
import com.yosip.client.module.player.*;
import com.yosip.client.module.render.*;
import com.yosip.client.module.world.*;
import net.minecraft.client.MinecraftClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ModuleManager {
    private static final Logger LOG = LoggerFactory.getLogger("yosip");
    private static final Map<Class<? extends Module>, Module> MODULES = new LinkedHashMap<>();

    private ModuleManager() {}

    public static void init() {
        // Order matters: it is the tick order. Inventory and survival helpers go first so that
        // combat and world modules can see that the hands are busy.
        register(new ClientSettings(), new AutoTotem(), new AutoArmor(), new AutoEat(), new ChestStealer(),
                new KillAura(), new TriggerBot(), new AimAssist(), new Criticals(), new Velocity(), new Reach(),
                new Sprint(), new Speed(), new NoSlow(), new Step(), new Spider(), new SafeWalk(),
                new AutoRespawn(), new InventoryMove(), new FastPlace(), new FastBreak(),
                new ESP(), new PlayerESP(), new ItemESP(), new Tracers(), new FullBright(), new NameTags(), new StorageESP(),
                new TargetHUD(), new Crosshair(), new ChinaHat(), new JumpCircles(), new Trails(), new HitParticles(),
                new Scaffold(), new Nuker(), new Timer(),
                new MiddleClickFriend(), new Notifications(), new AntiAFK(), new DiscordRPC(), new ModuleList());
    }

    private static void register(Module... modules) {
        for (Module m : modules) MODULES.put(m.getClass(), m);
    }

    public static <T extends Module> T get(Class<T> type) { return type.cast(MODULES.get(type)); }

    public static boolean on(Class<? extends Module> type) {
        Module m = MODULES.get(type);
        return m != null && m.isEnabled();
    }

    public static List<Module> all() { return new ArrayList<>(MODULES.values()); }

    public static List<Module> in(Category category) {
        return MODULES.values().stream().filter(m -> m.category == category).toList();
    }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        for (Module m : MODULES.values()) {
            if (!m.isEnabled()) continue;
            try {
                m.onTick();
            } catch (RuntimeException e) {
                LOG.error("Module {} failed, disabling it", m.name, e);
                m.setEnabled(false);
            }
        }
    }

    public static void onKey(int key) {
        for (Module m : MODULES.values()) {
            if (m.getKey() == key) m.toggle();
        }
    }
}
