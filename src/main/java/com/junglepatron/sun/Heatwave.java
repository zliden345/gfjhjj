package com.junglepatron.sun;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameRules;
import net.minecraft.world.Heightmap;
import net.minecraft.world.PersistentState;
import java.util.ArrayList;
import java.util.List;
import static net.minecraft.server.command.CommandManager.literal;

/** Событие «Зной»: жёлтое небо, пожары и солнечные твари. Идёт до заката. */
public final class Heatwave {
    private static final String TAG = "junglepatron_heat";
    private static final ServerBossBar BAR =
        new ServerBossBar(Text.translatable("event.junglepatron.heat"), BossBar.Color.YELLOW, BossBar.Style.PROGRESS);

    private static class State extends PersistentState {
        boolean active;
        int ticks;
        long rolledDay = -1;

        @Override
        public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            nbt.putBoolean("active", active);
            nbt.putInt("ticks", ticks);
            nbt.putLong("rolledDay", rolledDay);
            return nbt;
        }
    }

    private static final PersistentState.Type<State> TYPE = new PersistentState.Type<>(State::new, (nbt, registries) -> {
        State s = new State();
        s.active = nbt.getBoolean("active");
        s.ticks = nbt.getInt("ticks");
        s.rolledDay = nbt.getLong("rolledDay");
        return s;
    }, DataFixTypes.LEVEL);

    private static State state(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, "junglepatron_heat");
    }

    private static boolean day(ServerWorld world) {
        return world.getTimeOfDay() % 24000 < 11500;
    }

    public static boolean start(ServerWorld world) {
        MinecraftServer server = world.getServer();
        State s = state(server);
        if (s.active || world != server.getOverworld() || !day(world)) return false;
        s.active = true;
        s.ticks = 0;
        s.markDirty();
        world.setWeather(24000, 0, false, false);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            p.sendMessage(Text.translatable("message.junglepatron.heat_start").formatted(Formatting.GOLD, Formatting.BOLD));
            p.playSoundToPlayer(SoundEvents.ITEM_FIRECHARGE_USE, net.minecraft.sound.SoundCategory.AMBIENT, 1f, 0.5f);
        }
        return true;
    }

    private static void stop(MinecraftServer server) {
        State s = state(server);
        if (!s.active) return;
        s.active = false;
        s.markDirty();
        BAR.clearPlayers();
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, new SunPackets.Heat(false));
            p.sendMessage(Text.translatable("message.junglepatron.heat_end").formatted(Formatting.YELLOW));
        }
    }

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(Heatwave::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> BAR.clearPlayers());
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(
            literal("zhara").requires(src -> src.hasPermissionLevel(2))
                .then(literal("start").executes(ctx -> {
                    boolean ok = start(ctx.getSource().getServer().getOverworld());
                    ctx.getSource().sendFeedback(() -> Text.literal(ok ? "Зной начался" : "Сейчас нельзя: ночь или Зной уже идёт"), true);
                    return ok ? 1 : 0;
                }))
                .then(literal("stop").executes(ctx -> {
                    stop(ctx.getSource().getServer());
                    ctx.getSource().sendFeedback(() -> Text.literal("Зной остановлен"), true);
                    return 1;
                }))
                .then(literal("equip").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    ItemStack held = p.getMainHandStack();
                    if (!(held.getItem() instanceof AccessoryItem item)) return 0;
                    item.equip(p, held);
                    return 1;
                }))));
    }

    private static void tick(MinecraftServer server) {
        ServerWorld world = server.getOverworld();
        State s = state(server);
        Random random = world.getRandom();
        List<ServerPlayerEntity> players = world.getPlayers(p -> !p.isSpectator() && p.isAlive());
        if (!s.active) {
            long today = world.getTimeOfDay() / 24000;
            // Раз в день утром с маленьким шансом Зной начинается сам.
            if (server.getTicks() % 20 == 0 && !players.isEmpty() && today != s.rolledDay
                    && world.getTimeOfDay() % 24000 >= 1000 && day(world)) {
                s.rolledDay = today;
                s.markDirty();
                if (today > 2 && random.nextFloat() < 0.04f) start(world);
            }
            if (server.getTicks() % 100 == 0) cleanUp(world);
            return;
        }
        s.ticks++;
        s.markDirty();
        if (!day(world) || s.ticks > 12000) {
            stop(server);
            cleanUp(world);
            return;
        }
        if (s.ticks % 20 == 1) {
            BAR.setPercent(1f - Math.min(1f, (world.getTimeOfDay() % 24000) / 11500f));
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                ServerPlayNetworking.send(p, new SunPackets.Heat(true));
                if (p.getServerWorld() == world) BAR.addPlayer(p);
                else BAR.removePlayer(p);
            }
        }
        for (ServerPlayerEntity p : players) {
            if (s.ticks % 60 == 0 && world.getGameRules().getBoolean(GameRules.DO_FIRE_TICK)) ignite(world, p.getBlockPos(), random);
            if (s.ticks % 80 == 40) spawn(world, p, random);
        }
    }

    private static BlockPos surface(ServerWorld world, BlockPos around, int min, int max, Random random) {
        double angle = random.nextDouble() * Math.PI * 2;
        int distance = min + random.nextInt(max - min);
        BlockPos pos = around.add((int) (Math.cos(angle) * distance), 0, (int) (Math.sin(angle) * distance));
        if (!world.isChunkLoaded(pos)) return null;
        return world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, pos);
    }

    private static void ignite(ServerWorld world, BlockPos around, Random random) {
        if (random.nextFloat() > 0.5f) return;
        BlockPos pos = surface(world, around, 8, 40, random);
        if (pos == null || !world.getBlockState(pos).isAir()) return;
        BlockState below = world.getBlockState(pos.down());
        if (below.isOf(Blocks.GRASS_BLOCK) || below.isIn(BlockTags.SAND) || below.isIn(BlockTags.DIRT))
            world.setBlockState(pos, Blocks.FIRE.getDefaultState());
    }

    private static void spawn(ServerWorld world, ServerPlayerEntity player, Random random) {
        if (world.getDifficulty() == Difficulty.PEACEFUL) return;
        int near = world.getEntitiesByClass(MobEntity.class, new Box(player.getBlockPos()).expand(64),
            e -> e.getCommandTags().contains(TAG)).size();
        for (int i = 0, count = 1 + random.nextInt(3); i < count && near + i < 10; i++) {
            BlockPos pos = surface(world, player.getBlockPos(), 16, 36, random);
            if (pos == null || !world.getFluidState(pos.down()).isEmpty() || !world.getBlockState(pos).getFluidState().isEmpty())
                continue;
            int roll = random.nextInt(100);
            EntityType<? extends MobEntity> type = roll < 35 ? EntityType.HUSK
                : roll < 65 ? Sun.GHOUL : roll < 85 ? Sun.HOPPER : Sun.KNIGHT;
            MobEntity mob = type.spawn(world, pos, SpawnReason.EVENT);
            if (mob == null) continue;
            mob.addCommandTag(TAG);
            if (!player.isCreative()) mob.setTarget(player);
        }
    }

    /** Убирает тварей Зноя после его окончания. */
    private static void cleanUp(ServerWorld world) {
        List<Entity> gone = new ArrayList<>();
        for (Entity e : world.iterateEntities())
            if (e.getCommandTags().contains(TAG)) gone.add(e);
        gone.forEach(Entity::discard);
    }
}
