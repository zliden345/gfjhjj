package com.yosip.selftest;

import com.yosip.client.core.*;
import com.yosip.client.core.Module;
import com.yosip.client.hud.HudManager;
import com.yosip.client.mixin.MinecraftClientAccessor;
import com.yosip.client.module.combat.*;
import com.yosip.client.module.misc.*;
import com.yosip.client.module.movement.*;
import com.yosip.client.module.player.*;
import com.yosip.client.module.render.*;
import com.yosip.client.module.world.*;
import com.yosip.client.render.WorldOverlay;
import com.yosip.client.ui.ClickGuiScreen;
import com.yosip.client.ui.HudEditorScreen;
import com.yosip.client.util.Notifier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.block.Blocks;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.level.LevelInfo;
import org.spongepowered.asm.mixin.MixinEnvironment;

import java.io.IOException;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** CI only: drives the real game and checks every module. Never part of the released jar. */
public class SelfTest implements ClientModInitializer {
    private final MinecraftClient mc = MinecraftClient.getInstance();
    private final AtomicInteger ticks = new AtomicInteger();
    private final Path report = Path.of(System.getenv("CI_OUT"), "selftest.txt");
    private int passed, failed;
    private int bx, by, bz;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(c -> ticks.incrementAndGet());
        Thread t = new Thread(this::run, "selftest");
        t.setDaemon(true);
        t.start();
    }

    private void log(String s) {
        System.out.println("[selftest] " + s);
        try {
            Files.writeString(report, s + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
        }
    }

    private interface Action { void run() throws Exception; }

    private void test(String name, Action step) {
        try {
            reset();
            step.run();
            passed++;
            log("PASS " + name);
        } catch (Throwable e) {
            failed++;
            log("FAIL " + name + ": " + e);
        }
    }

    private static void check(boolean ok, String detail) {
        if (!ok) throw new AssertionError(detail);
    }

    private <T> T game(Supplier<T> s) { return mc.submit(s).join(); }
    private void run(Runnable r) { mc.submit(r).join(); }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
        }
    }

    private void waitTicks(int n) {
        int end = ticks.get() + n;
        while (ticks.get() < end) sleep(10);
    }

    private boolean waitFor(BooleanSupplier condition, int maxTicks) {
        int end = ticks.get() + maxTicks;
        while (ticks.get() < end) {
            if (game(condition::getAsBoolean)) return true;
            sleep(50);
        }
        return false;
    }

    private void cmd(String command) {
        IntegratedServer server = mc.getServer();
        server.submit(() -> server.getCommandManager().executeWithPrefix(server.getCommandSource(), command)).join();
    }

    private ServerPlayerEntity serverPlayer() { return mc.getServer().getPlayerManager().getPlayerList().getFirst(); }

    private <T extends Module> T on(Class<T> type) {
        T m = ModuleManager.get(type);
        run(() -> m.setEnabled(true));
        return m;
    }

    private void off(Class<? extends Module> type) { run(() -> ModuleManager.get(type).setEnabled(false)); }

    private String me() { return game(() -> mc.player.getGameProfile().getName()); }

    private void tp(double x, double y, double z, float yaw, float pitch) {
        cmd("tp " + me() + " " + x + " " + y + " " + z + " " + yaw + " " + pitch);
        waitTicks(6);
    }

    /** Offsets from the test origin; yaw 0 looks towards +Z. */
    private void setBlock(int dx, int dy, int dz, String block) {
        cmd("setblock " + (bx + dx) + " " + (by + dy) + " " + (bz + dz) + " " + block);
    }

    private void give(String item) { cmd("give " + me() + " " + item); }

    private void reset() {
        run(() -> {
            for (Module m : ModuleManager.all()) {
                if (!(m instanceof ModuleList || m instanceof Notifications)) m.setEnabled(false);
                m.settings.forEach(Setting::reset);
            }
            mc.setScreen(null);
            net.minecraft.client.option.KeyBinding.unpressAll();
        });
        String me = me();
        cmd("clear " + me);
        cmd("effect clear " + me);
        cmd("kill @e[type=!player]");
        cmd("fill " + (bx - 8) + " " + by + " " + (bz - 8) + " " + (bx + 8) + " " + (by + 14) + " " + (bz + 20) + " air");
        cmd("fill " + (bx - 8) + " " + (by - 1) + " " + (bz - 8) + " " + (bx + 8) + " " + (by - 1) + " " + (bz + 20) + " grass_block");
        cmd("effect give " + me + " instant_health 1 10 true");
        cmd("effect give " + me + " saturation 1 20 true");
        tp(bx + 0.5, by, bz + 0.5, 0, 0);
        run(() -> mc.player.getInventory().setSelectedSlot(0));
        cmd("kill @e[type=item]");
        waitTicks(4);
    }

    private double walk(int n) {
        Vec3d from = game(() -> mc.player.getPos());
        run(() -> mc.options.forwardKey.setPressed(true));
        waitTicks(n);
        run(() -> mc.options.forwardKey.setPressed(false));
        Vec3d to = game(() -> mc.player.getPos());
        return Math.hypot(to.x - from.x, to.z - from.z);
    }

    private ZombieEntity zombie(double dx, double dz) {
        cmd("summon zombie " + (bx + 0.5 + dx) + " " + by + " " + (bz + 0.5 + dz) + " {NoAI:1b,PersistenceRequired:1b}");
        waitTicks(12);
        var list = mc.getServer().submit(() -> mc.getServer().getOverworld().getEntitiesByClass(ZombieEntity.class,
                serverPlayer().getBoundingBox().expand(20), z -> true)).join();
        check(!list.isEmpty(), "zombie did not spawn");
        return list.getFirst();
    }

    private void shot(String name) {
        waitTicks(4);
        sleep(400);
        run(() -> ScreenshotRecorder.saveScreenshot(mc.runDirectory, name + ".png", mc.getFramebuffer(), t -> {}));
        sleep(600);
    }

    private void xdo(String... args) throws Exception {
        String[] all = new String[args.length + 1];
        all[0] = "xdotool";
        System.arraycopy(args, 0, all, 1, args.length);
        new ProcessBuilder(all).inheritIO().start().waitFor();
    }

    private void run() {
        try {
            while (game(() -> !(mc.currentScreen instanceof com.yosip.client.ui.MainMenuScreen) || mc.getOverlay() != null)) sleep(500);
            sleep(1500);
            log("PASS custom main menu replaces the title screen");
            passed++;
            shot("04_main_menu");
            menuTests();
            run(() -> {
                var rules = new GameRules(DataConfiguration.SAFE_MODE.enabledFeatures());
                var info = new LevelInfo("selftest", GameMode.SURVIVAL, false, Difficulty.NORMAL, true, rules, DataConfiguration.SAFE_MODE);
                mc.createIntegratedServerLoader().createAndStart("selftest" + System.currentTimeMillis(), info,
                        new GeneratorOptions(1L, false, false), WorldPresets::createTestOptions, new TitleScreen());
            });
            check(waitFor(() -> mc.player != null && mc.world != null && mc.currentScreen == null, 2400), "world did not load");
            waitTicks(60);
            cmd("gamerule doMobSpawning false");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doWeatherCycle false");
            cmd("gamerule sendCommandFeedback false");
            cmd("gamerule announceAdvancements false");
            cmd("time set midnight");
            BlockPos origin = game(() -> mc.player.getBlockPos());
            bx = origin.getX();
            by = origin.getY();
            bz = origin.getZ();
            log("world loaded at " + origin.toShortString());
            tests();
        } catch (Throwable e) {
            failed++;
            log("FAIL harness: " + e);
            e.printStackTrace();
        }
        log("DONE passed=" + passed + " failed=" + failed);
        mc.execute(mc::scheduleStop);
    }

    private void type(String text) {
        run(() -> text.chars().forEach(c -> mc.currentScreen.charTyped((char) c, 0)));
        run(() -> mc.currentScreen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, 0, 0));
    }

    /** Before a world exists: the account switcher. */
    private void menuTests() {
        try {
            String launcher = game(() -> mc.getSession().getUsername());
            run(() -> mc.setScreen(new com.yosip.client.ui.AccountScreen(mc.currentScreen)));
            waitTicks(5);
            type("ab");
            check(com.yosip.client.account.Accounts.names().isEmpty(), "short name accepted");
            run(() -> { for (int i = 0; i < 2; i++) mc.currentScreen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE, 0, 0); });
            type("Second_Nick");
            type("Yosip_Test");
            check(game(() -> mc.getSession().getUsername()).equals("Yosip_Test"), "session not switched");
            shot("05_accounts");
            run(() -> com.yosip.client.account.Accounts.use(""));
            check(game(() -> mc.getSession().getUsername()).equals(launcher), "launcher account not restored");
            run(() -> com.yosip.client.account.Accounts.use("Yosip_Test"));
            passed++;
            log("PASS account switching in the menu");
        } catch (Throwable e) {
            failed++;
            log("FAIL account switching: " + e);
        }
        run(() -> mc.setScreen(new TitleScreen()));
    }

    private void tests() {
        test("world joined with the chosen account", () ->
                check(me().equals("Yosip_Test") && serverPlayer().getGameProfile().getName().equals("Yosip_Test"), me()));

        test("TargetHUD, HitParticles and Crosshair", () -> {
            ZombieEntity z = zombie(0, 2);
            TargetHUD hud = on(TargetHUD.class);
            on(HitParticles.class);
            on(Crosshair.class);
            on(KillAura.class);
            check(waitFor(() -> hud.target() != null && z.getHealth() < z.getMaxHealth(), 60), "no target");
            shot("06_target");
        });

        test("ChinaHat, Trails and JumpCircles", () -> {
            on(ChinaHat.class);
            Trails trails = on(Trails.class);
            JumpCircles circles = on(JumpCircles.class);
            run(() -> {
                mc.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_BACK);
                mc.player.setPitch(25);
                mc.options.forwardKey.setPressed(true);
            });
            waitTicks(12);
            run(() -> mc.options.jumpKey.setPressed(true));
            boolean jumped = waitFor(() -> !circles.circles().isEmpty(), 30);
            run(() -> mc.options.jumpKey.setPressed(false));
            waitTicks(3);
            check(jumped, "no jump circle");
            check(trails.points().size() > 5, "no trail");
            check(WorldOverlay.cosmetics >= 3, "drawn " + WorldOverlay.cosmetics);
            shot("07_visuals");
            run(() -> {
                mc.options.forwardKey.setPressed(false);
                mc.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);
            });
        });

        test("mixins apply", () -> run(() -> MixinEnvironment.getCurrentEnvironment().audit()));

        test("Right Shift opens the menu (real key press)", () -> {
            xdo("keydown", "Shift_R");
            sleep(200);
            xdo("keyup", "Shift_R");
            check(waitFor(() -> mc.currentScreen instanceof ClickGuiScreen, 60), "menu did not open");
        });

        test("module key bind", () -> {
            run(() -> ModuleManager.get(Sprint.class).setKey(org.lwjgl.glfw.GLFW.GLFW_KEY_G));
            xdo("key", "g");
            check(waitFor(() -> ModuleManager.on(Sprint.class), 60), "G did not toggle Sprint");
            run(() -> ModuleManager.get(Sprint.class).setKey(-1));
        });

        test("Sprint", () -> {
            on(Sprint.class);
            run(() -> mc.options.forwardKey.setPressed(true));
            boolean sprinting = waitFor(() -> mc.player.isSprinting(), 30);
            run(() -> mc.options.forwardKey.setPressed(false));
            check(sprinting, "not sprinting");
        });

        test("Speed", () -> {
            double base = walk(20);
            tp(bx + 0.5, by, bz + 0.5, 0, 0);
            Speed s = on(Speed.class);
            run(() -> ((Setting.Num) s.settings.get(1)).set(10.0));
            double fast = walk(20);
            check(fast > base * 1.3, "normal " + base + " fast " + fast);
        });

        test("Step", () -> {
            for (int x = -2; x <= 2; x++) for (int z = 3; z <= 10; z++) setBlock(x, 0, z, "stone");
            waitTicks(5);
            on(Step.class);
            walk(25);
            double y = game(() -> mc.player.getY());
            check(y > by + 0.9, "y=" + y);
        });

        test("Spider", () -> {
            for (int x = -2; x <= 2; x++) for (int dy = 0; dy < 8; dy++) setBlock(x, dy, 2, "stone");
            waitTicks(5);
            on(Spider.class);
            run(() -> mc.options.forwardKey.setPressed(true));
            boolean up = waitFor(() -> mc.player.getY() > by + 3, 60);
            run(() -> mc.options.forwardKey.setPressed(false));
            check(up, "y=" + game(() -> mc.player.getY()));
        });

        test("SafeWalk", () -> {
            for (int z = 0; z <= 2; z++) setBlock(0, 6, z, "stone");
            waitTicks(5);
            tp(bx + 0.5, by + 7, bz + 0.5, 0, 0);
            on(SafeWalk.class);
            walk(40);
            double y = game(() -> mc.player.getY());
            check(y > by + 6.9, "fell to y=" + y);
        });

        test("NoSlow (cobweb)", () -> {
            for (int z = 0; z <= 6; z++) setBlock(0, 0, z, "cobweb");
            waitTicks(8);
            double slow = walk(20);
            tp(bx + 0.5, by, bz + 0.5, 0, 0);
            on(NoSlow.class);
            double free = walk(20);
            check(free > slow * 2, "web " + slow + " noslow " + free);
        });

        test("NoSlow (eating)", () -> {
            give("golden_apple 8");
            waitTicks(10);
            run(() -> mc.options.useKey.setPressed(true));
            waitTicks(4);
            double slow = walk(14);
            run(() -> mc.options.useKey.setPressed(false));
            tp(bx + 0.5, by, bz + 0.5, 0, 0);
            on(NoSlow.class);
            run(() -> mc.options.useKey.setPressed(true));
            waitTicks(4);
            double free = walk(14);
            run(() -> mc.options.useKey.setPressed(false));
            check(free > slow * 1.8, "eating " + slow + " noslow " + free);
        });

        test("Reach", () -> {
            double before = game(() -> mc.player.getEntityInteractionRange());
            on(Reach.class);
            double after = game(() -> mc.player.getEntityInteractionRange());
            check(before == 3.0 && after == 3.5, before + " -> " + after);
        });

        test("KillAura", () -> {
            ZombieEntity z = zombie(0, -2);
            on(Criticals.class);
            on(KillAura.class);
            check(waitFor(() -> z.getHealth() < z.getMaxHealth(), 60), "no damage, hp=" + z.getHealth());
        });

        test("Criticals (packet) deals bonus damage", () -> {
            give("iron_sword");
            ZombieEntity a = zombie(0, 2);
            waitTicks(25);
            run(() -> mc.interactionManager.attackEntity(mc.player, mc.world.getEntityById(a.getId())));
            waitTicks(8);
            float normal = a.getMaxHealth() - a.getHealth();
            cmd("kill @e[type=zombie]");
            cmd("kill @e[type=item]");
            waitTicks(25);
            ZombieEntity b = zombie(0, 2);
            on(Criticals.class);
            waitTicks(25);
            run(() -> mc.interactionManager.attackEntity(mc.player, mc.world.getEntityById(b.getId())));
            waitTicks(8);
            float crit = b.getMaxHealth() - b.getHealth();
            check(normal > 0 && crit > normal * 1.2f, "normal " + normal + " crit " + crit);
        });

        test("Criticals (jump) with KillAura", () -> {
            ZombieEntity z = zombie(0, 2);
            Criticals c = on(Criticals.class);
            run(() -> ((Setting.Mode) c.settings.getFirst()).set("Jump"));
            waitTicks(20);
            on(KillAura.class);
            check(waitFor(() -> z.getHealth() < z.getMaxHealth(), 80), "no damage");
            float dealt = z.getMaxHealth() - z.getHealth();
            check(dealt > 1.2f, "not critical, damage " + dealt);
        });

        test("Criticals while sprinting", () -> {
            ZombieEntity z = zombie(0, 3);
            on(Criticals.class);
            waitTicks(20);
            run(() -> {
                mc.player.setSprinting(true);
                mc.interactionManager.attackEntity(mc.player, mc.world.getEntityById(z.getId()));
            });
            waitTicks(8);
            float dealt = z.getMaxHealth() - z.getHealth();
            check(dealt > 1.2f, "not critical, damage " + dealt);
        });

        test("TriggerBot", () -> {
            ZombieEntity z = zombie(0, 2);
            on(TriggerBot.class);
            check(waitFor(() -> z.getHealth() < z.getMaxHealth(), 60), "no damage");
        });

        test("AimAssist", () -> {
            zombie(1.5, 3);
            float before = game(() -> mc.player.getYaw());
            on(AimAssist.class);
            waitTicks(20);
            float after = game(() -> mc.player.getYaw());
            check(before - after > 15, "yaw " + before + " -> " + after);
        });

        test("Velocity", () -> {
            Action push = () -> mc.getServer().submit(() -> {
                ServerPlayerEntity p = serverPlayer();
                p.setVelocity(0, 0.3, 1.0);
                p.velocityModified = true;
            }).join();
            push.run();
            waitTicks(20);
            double normal = game(() -> mc.player.getZ()) - (bz + 0.5);
            tp(bx + 0.5, by, bz + 0.5, 0, 0);
            waitTicks(10);
            on(Velocity.class);
            push.run();
            waitTicks(20);
            double reduced = game(() -> mc.player.getZ()) - (bz + 0.5);
            check(normal > 1 && Math.abs(reduced) < 0.2, "normal " + normal + " with module " + reduced);
        });

        test("AutoTotem", () -> {
            on(AutoTotem.class);
            give("totem_of_undying");
            check(waitFor(() -> mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING), 60), "offhand empty");
        });

        test("AutoArmor", () -> {
            on(AutoArmor.class);
            give("iron_helmet");
            give("iron_chestplate");
            give("iron_leggings");
            give("iron_boots");
            check(waitFor(() -> mc.player.getArmor() == 15, 100), "armor=" + game(() -> mc.player.getArmor()));
            give("diamond_chestplate");
            check(waitFor(() -> mc.player.getArmor() == 17, 100), "no upgrade, armor=" + game(() -> mc.player.getArmor()));
        });

        test("AutoEat", () -> {
            cmd("effect give " + me() + " hunger 8 255");
            check(waitFor(() -> mc.player.getHungerManager().getFoodLevel() <= 12, 200), "not hungry");
            cmd("effect clear " + me());
            give("cooked_beef 8");
            waitTicks(5);
            int before = game(() -> mc.player.getHungerManager().getFoodLevel());
            on(AutoEat.class);
            check(waitFor(() -> mc.player.getHungerManager().getFoodLevel() > before, 100), "did not eat from " + before);
        });

        test("AutoRespawn", () -> {
            on(AutoRespawn.class);
            cmd("kill " + me());
            sleep(300);
            check(waitFor(() -> mc.player.isAlive() && mc.currentScreen == null, 100), "still dead");
            waitTicks(20);
        });

        test("InventoryMove (real key press)", () -> {
            on(InventoryMove.class);
            run(() -> mc.setScreen(new net.minecraft.client.gui.screen.ingame.InventoryScreen(mc.player)));
            double z = game(() -> mc.player.getZ());
            xdo("keydown", "w");
            waitTicks(20);
            xdo("keyup", "w");
            double moved = game(() -> mc.player.getZ()) - z;
            check(moved > 1, "moved " + moved);
        });

        test("FastPlace", () -> {
            give("cobblestone 64");
            waitTicks(5);
            on(FastPlace.class);
            run(() -> ((MinecraftClientAccessor) mc).yosip$setItemUseCooldown(4));
            waitTicks(2);
            int cooldown = game(() -> ((MinecraftClientAccessor) mc).yosip$getItemUseCooldown());
            check(cooldown <= 0, "cooldown " + cooldown);
        });

        test("FastBreak", () -> {
            float before = game(() -> mc.player.getBlockBreakingSpeed(Blocks.DIRT.getDefaultState()));
            on(FastBreak.class);
            float after = game(() -> mc.player.getBlockBreakingSpeed(Blocks.DIRT.getDefaultState()));
            check(after > before * 1.3f, before + " -> " + after);
        });

        test("ChestStealer", () -> {
            setBlock(0, 0, 2, "chest{Items:[{Slot:0b,id:\"minecraft:diamond\",count:5},{Slot:13b,id:\"minecraft:emerald\",count:3}]}");
            waitTicks(10);
            on(ChestStealer.class);
            BlockPos pos = new BlockPos(bx, by, bz + 2);
            run(() -> mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                    new BlockHitResult(Vec3d.ofCenter(pos), Direction.NORTH, pos, false)));
            check(waitFor(() -> mc.player.getInventory().count(Items.DIAMOND) == 5
                    && mc.player.getInventory().count(Items.EMERALD) == 3 && mc.currentScreen == null, 80), "items not taken");
        });

        test("Nuker", () -> {
            for (int x = -1; x <= 1; x++) setBlock(x, 0, 2, "dirt");
            waitTicks(8);
            on(Nuker.class);
            check(waitFor(() -> mc.world.getBlockState(new BlockPos(bx - 1, by, bz + 2)).isAir()
                    && mc.world.getBlockState(new BlockPos(bx, by, bz + 2)).isAir()
                    && mc.world.getBlockState(new BlockPos(bx + 1, by, bz + 2)).isAir(), 200), "blocks remain");
        });

        test("Scaffold", () -> {
            setBlock(0, 6, 0, "stone");
            waitTicks(5);
            tp(bx + 0.5, by + 7, bz + 0.5, 0, 0);
            give("cobblestone 64");
            waitTicks(5);
            on(Scaffold.class);
            on(SafeWalk.class);
            double distance = walk(40);
            double y = game(() -> mc.player.getY());
            check(distance > 3 && y > by + 6.9, "walked " + distance + " y=" + y);
        });

        test("Timer", () -> {
            int a = ticks.get();
            sleep(3000);
            int normal = ticks.get() - a;
            on(Timer.class);
            run(() -> ((Setting.Num) ModuleManager.get(Timer.class).settings.getFirst()).set(3.0));
            sleep(500);
            int b = ticks.get();
            sleep(3000);
            int fast = ticks.get() - b;
            check(fast > normal * 1.6, "ticks in 3s: " + normal + " -> " + fast);
        });

        test("FullBright", () -> {
            double before = game(() -> mc.options.getGamma().getValue());
            on(FullBright.class);
            waitTicks(3);
            double during = game(() -> mc.options.getGamma().getValue());
            off(FullBright.class);
            double after = game(() -> mc.options.getGamma().getValue());
            check(during == 15 && after == before, before + " " + during + " " + after);
        });

        test("AntiAFK", () -> {
            AntiAFK afk = on(AntiAFK.class);
            run(() -> ((Setting.Num) afk.settings.getFirst()).set(5.0));
            float before = game(() -> mc.player.getYaw());
            check(waitFor(() -> mc.player.getYaw() != before, 140), "did not move");
        });

        test("DiscordRPC (fake Discord socket)", () -> {
            Path path = Path.of(System.getenv("XDG_RUNTIME_DIR"), "discord-ipc-0");
            Files.deleteIfExists(path);
            var got = new java.util.concurrent.CompletableFuture<String>();
            try (ServerSocketChannel server = ServerSocketChannel.open(StandardProtocolFamily.UNIX)) {
                server.bind(UnixDomainSocketAddress.of(path));
                Thread t = new Thread(() -> {
                    try (SocketChannel c = server.accept()) {
                        for (int i = 0; i < 2; i++) {
                            ByteBuffer head = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);
                            while (head.hasRemaining()) c.read(head);
                            ByteBuffer body = ByteBuffer.allocate(head.getInt(4));
                            while (body.hasRemaining()) c.read(body);
                            if (i == 1) got.complete(new String(body.array(), StandardCharsets.UTF_8));
                            ByteBuffer reply = ByteBuffer.allocate(10).order(ByteOrder.LITTLE_ENDIAN);
                            reply.putInt(1).putInt(2).put((byte) '{').put((byte) '}').flip();
                            c.write(reply);
                        }
                    } catch (IOException e) {
                        got.completeExceptionally(e);
                    }
                });
                t.setDaemon(true);
                t.start();
                run(() -> ((Setting.Text) ModuleManager.get(DiscordRPC.class).settings.getFirst()).set("123456789012345678"));
                on(DiscordRPC.class);
                String frame = got.get(15, java.util.concurrent.TimeUnit.SECONDS);
                check(frame.contains("SET_ACTIVITY") && frame.contains("Yosip Client"), frame);
            }
        });

        test("Notifications", () -> {
            run(() -> ModuleManager.get(Sprint.class).toggle());
            check(game(() -> Notifier.active().stream().anyMatch(n -> n.title.equals("Sprint"))), "no notification");
        });

        test("config save and load", () -> {
            Reach reach = ModuleManager.get(Reach.class);
            run(() -> {
                reach.entity.set(4.2);
                reach.setEnabled(true);
                reach.setKey(82);
                HudManager.elements().get(1).x = 0.5f;
                FriendManager.add("Steve");
                ConfigManager.save("ci-test");
                reach.entity.reset();
                reach.setEnabled(false);
                reach.setKey(-1);
                HudManager.elements().get(1).reset();
                FriendManager.clear();
                ConfigManager.load("ci-test");
            });
            check(reach.entity.get() == 4.2 && reach.isEnabled() && reach.getKey() == 82
                    && HudManager.elements().get(1).x == 0.5f && FriendManager.all().contains("Steve"), "values not restored");
            run(() -> {
                ConfigManager.delete("ci-test");
                reach.setKey(-1);
                HudManager.elements().get(1).reset();
                FriendManager.clear();
            });
        });

        test("world render modules and MiddleClickFriend", () -> {
            cmd("time set noon");
            setBlock(-3, 0, 6, "chest");
            setBlock(-4, 0, 7, "ender_chest");
            zombie(2.5, 6);
            cmd("summon cow " + (bx + 4.5) + " " + by + " " + (bz + 8.5) + " {NoAI:1b}");
            cmd("summon item " + (bx - 1.5) + " " + by + " " + (bz + 4.5) + " {Item:{id:\"minecraft:diamond\",count:3},PickupDelay:32767}");
            run(() -> {
                var fake = new OtherClientPlayerEntity(mc.world, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "Enemy"));
                fake.setId(999999);
                fake.refreshPositionAndAngles(bx + 0.5, by, bz + 3.0, 180, 0);
                mc.world.addEntity(fake);
            });
            waitTicks(20);
            MiddleClickFriend friend = on(MiddleClickFriend.class);
            check(waitFor(() -> friend.handlePick(), 20), "crosshair not on the player");
            check(FriendManager.all().contains("Enemy"), "not added");
            run(friend::handlePick);
            check(!FriendManager.all().contains("Enemy"), "not removed");
            on(ESP.class);
            on(PlayerESP.class);
            on(ItemESP.class);
            on(Tracers.class);
            on(StorageESP.class);
            on(NameTags.class);
            run(() -> mc.player.setPitch(12));
            waitTicks(30);
            check(WorldOverlay.drawn >= 5, "shapes drawn: " + WorldOverlay.drawn);
            on(KillAura.class);
            run(() -> ((Setting.Num) ModuleManager.get(KillAura.class).settings.getFirst()).set(2.0));
            run(() -> ((Setting.Bool) ModuleManager.get(Tracers.class).settings.get(2)).set(true));
            shot("01_hud_esp");
            on(Sprint.class);
            on(Velocity.class);
            run(() -> mc.setScreen(new ClickGuiScreen()));
            waitTicks(20);
            shot("02_menu_combat");
            run(() -> mc.setScreen(new HudEditorScreen()));
            shot("03_hud_editor");
            run(() -> mc.setScreen(null));
        });
    }
}
