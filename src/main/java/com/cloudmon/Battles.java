package com.cloudmon;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.particle.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.util.Formatting;
import java.util.*;

/** Пошаговые бои. Вся логика на сервере, клиент только рисует. */
public final class Battles {
    private static final class Battle {
        CloudmonEntity wild, partner;
        List<TeamState.Member> team;
        int[] hp;
        int active, foeHp, foeLevel, startMy, startFoe;
        NbtList events = new NbtList();
        Species foe;
        /** Противник в начале хода: его показывает анимация, даже если тренер уже сменил бойца. */
        Species shownFoe;
        int shownLevel;
        boolean over, wasOut;
        final List<String> log = new ArrayList<>();
        /** Бой с тренером или лидером: имя противника и его очередь клаудмонов. */
        String trainer = "";
        final Deque<Species> queue = new ArrayDeque<>();
        final Deque<Integer> levels = new ArrayDeque<>();
        TrainerEntity npc;
        Gyms gym;
        final Map<TeamState.Member, Condition> conditions = new HashMap<>();
        final Condition foeCondition = new Condition();
        boolean trained() { return !trainer.isEmpty(); }
        Condition condition(boolean mine) {
            return mine ? conditions.computeIfAbsent(member(), k -> new Condition()) : foeCondition;
        }
        TeamState.Member member() { return team.get(active); }
        Species mine() { return member().species; }
        int foeMax() { return TeamState.Member.maxHp(foe, foeLevel); }
        void turn() { log.clear(); events = new NbtList(); startMy = hp[active]; startFoe = foeHp; shownFoe = foe; shownLevel = foeLevel; }
        void event(String type, boolean me, int element, boolean ok) {
            NbtCompound c = new NbtCompound();
            c.putString("type", type);
            c.putBoolean("me", me);
            c.putInt("element", element);
            c.putBoolean("ok", ok);
            c.putInt("my", hp[active]);
            c.putInt("foe", foeHp);
            events.add(c);
        }
    }

    private static final class Condition {
        Status status = Status.NONE;
        int turns;
    }

    private static final Map<UUID, Battle> ACTIVE = new HashMap<>();
    private static final Random RNG = new Random();
    private static final double STONE_BONUS = 1.1;

    public static boolean busy(UUID id) { return ACTIVE.containsKey(id); }

    public static void start(ServerPlayerEntity p, CloudmonEntity wild) {
        if (busy(p.getUuid()) || wild.inBattle) return;
        Battle b = prepare(p);
        if (b == null) return;
        b.wild = wild;
        b.foe = wild.species();
        b.foeLevel = Math.max(2, Math.min(50, b.member().level + RNG.nextInt(4) - 2));
        wild.inBattle = true;
        wild.setAiDisabled(true);
        begin(p, b, "Дикий " + b.foe.title + " вступает в бой!");
    }

    public static void startTrainer(ServerPlayerEntity p, TrainerEntity npc) {
        if (busy(p.getUuid())) return;
        Battle b = prepare(p);
        if (b == null) return;
        b.trainer = "Тренер";
        b.npc = npc;
        List<Species> pool = Arrays.stream(Species.values()).filter(s -> s.base == null).toList();
        int level = b.member().level;
        int count = 2 + RNG.nextInt(2);
        for (int i = 0; i < count; i++) {
            Species s = pool.get(RNG.nextInt(pool.size()));
            int foeLevel = Math.max(2, Math.min(50, level + RNG.nextInt(3) - 1));
            if (s.evolution() != null && foeLevel >= s.evolveLevel()) s = s.evolution();
            b.queue.add(s);
            b.levels.add(foeLevel);
        }
        if (!nextFoe(p, b, npc.getPos())) return;
        begin(p, b, "Тренер вызывает вас! Его первый боец: " + b.foe.title);
    }

    public static void startGym(ServerPlayerEntity p, Gyms gym) {
        if (busy(p.getUuid())) return;
        Battle b = prepare(p);
        if (b == null) return;
        b.trainer = gym.leader;
        b.gym = gym;
        for (int i = 0; i < gym.team.size(); i++) {
            b.queue.add(gym.team.get(i));
            b.levels.add(gym.level + i);
        }
        Vec3d look = Vec3d.fromPolar(0, p.getYaw()).multiply(4);
        if (!nextFoe(p, b, p.getPos().add(look))) return;
        begin(p, b, gym.leader + " принимает вызов! Первый боец: " + b.foe.title);
    }

    /** Выпускает следующего клаудмона тренера. */
    private static boolean nextFoe(ServerPlayerEntity p, Battle b, Vec3d at) {
        ServerWorld world = p.getServerWorld();
        Species species = b.queue.poll();
        Integer level = b.levels.poll();
        if (species == null || level == null) return false;
        CloudmonEntity e = CloudmonMod.TYPES.get(species).create(world, SpawnReason.COMMAND);
        if (e == null) return false;
        if (b.wild != null) b.wild.discard();
        e.inBattle = true;
        e.temporary = true;
        e.setAiDisabled(true);
        float yaw = (float) Math.toDegrees(Math.atan2(-(p.getX() - at.x), p.getZ() - at.z));
        e.refreshPositionAndAngles(at.x, at.y, at.z, yaw, 0);
        e.setHeadYaw(yaw);
        e.setBodyYaw(yaw);
        world.spawnEntity(e);
        b.wild = e;
        b.foe = species;
        b.foeLevel = level;
        b.foeHp = b.foeMax();
        b.foeCondition.status = Status.NONE;
        TeamState.get(p.server).see(p.getUuid(), species);
        return true;
    }

    private static Battle prepare(ServerPlayerEntity p) {
        List<TeamState.Member> team = TeamState.get(p.server).team(p.getUuid());
        if (team.isEmpty()) { Menus.open(p); return null; }
        Battle b = new Battle();
        b.team = team;
        b.hp = team.stream().mapToInt(TeamState.Member::hp).toArray();
        while (b.active < team.size() && b.hp[b.active] <= 0) b.active++;
        if (b.active >= team.size()) {
            Chat.say(p, "Все клаудмоны без сил. Нужна медицинская установка.", Formatting.RED);
            return null;
        }
        return b;
    }

    private static void begin(ServerPlayerEntity p, Battle b, String message) {
        if (!b.trained()) {
            b.foeHp = b.foeMax();
            TeamState.get(p.server).see(p.getUuid(), b.foe);
        }
        b.startMy = b.hp[b.active];
        b.startFoe = b.foeHp;
        b.shownFoe = b.foe;
        b.shownLevel = b.foeLevel;
        b.wasOut = Companions.isOut(p.getUuid());
        Companions.recall(p.getUuid());
        spawnPartner(p, b);
        ACTIVE.put(p.getUuid(), b);
        b.log.add(message);
        send(p);
    }

    private static void spawnPartner(ServerPlayerEntity p, Battle b) {
        if (b.partner != null) b.partner.discard();
        ServerWorld world = p.getServerWorld();
        b.partner = CloudmonMod.TYPES.get(b.mine()).create(world, SpawnReason.COMMAND);
        if (b.partner == null) return;
        b.partner.partner = true;
        b.partner.setStones(b.member().stones);
        b.partner.setAiDisabled(true);
        double x = (p.getX() + b.wild.getX()) / 2, z = (p.getZ() + b.wild.getZ()) / 2;
        float yaw = (float) Math.toDegrees(Math.atan2(-(b.wild.getX() - x), b.wild.getZ() - z));
        b.partner.refreshPositionAndAngles(x, p.getY(), z, yaw, 0);
        b.partner.setHeadYaw(yaw);
        b.partner.setBodyYaw(yaw);
        Companions.appear(p, b.partner);
    }

    public static void send(ServerPlayerEntity p) {
        Battle b = ACTIVE.get(p.getUuid());
        if (b == null) return;
        for (int i = 0; i < b.team.size(); i++) {
            TeamState.Member m = b.team.get(i);
            m.damage = m.maxHp() - b.hp[i];
            if (b.hp[i] <= 0) m.fainted = true;
        }
        TeamState.get(p.server).markDirty();
        NbtCompound data = new NbtCompound();
        data.putBoolean("learn", b.over && b.team.stream().anyMatch(TeamState.Member::pending));
        data.putString("screen", "battle");
        data.put("team", TeamState.write(b.team));
        data.put("events", b.events);
        data.putInt("startMy", b.startMy);
        data.putInt("startFoe", b.startFoe);
        data.putInt("foeLevel", b.foeLevel);
        data.putIntArray("hp", b.hp);
        data.putInt("active", b.active);
        data.putString("foe", b.foe.id);
        data.putString("shownFoe", b.shownFoe.id);
        data.putInt("shownLevel", b.shownLevel);
        data.putInt("foeHp", b.foeHp);
        data.putBoolean("over", b.over);
        data.putString("trainer", b.trainer);
        data.putInt("foesLeft", b.queue.size());
        data.putString("myStatus", b.condition(true).status.title);
        data.putString("foeStatus", b.foeCondition.status.title);
        data.putInt("potions", p.getInventory().count(CloudmonMod.POTION) + p.getInventory().count(CloudmonMod.SUPER_POTION));
        data.putInt("balls", p.getInventory().count(CloudmonMod.CLOUDBALL));
        data.putString("log", String.join("\n", b.log.subList(Math.max(0, b.log.size() - 4), b.log.size())));
        ServerPlayNetworking.send(p, new Net.State(data));
    }

    private static Battle current(ServerPlayerEntity p) {
        Battle b = ACTIVE.get(p.getUuid());
        if (b != null) b.turn();
        return b;
    }

    public static void move(ServerPlayerEntity p, int index) {
        Battle b = current(p);
        if (b == null || index < 0 || index >= 4 || b.hp[b.active] <= 0) return;
        Move mine = b.member().moves().get(index);
        // Паралич вдвое снижает скорость.
        double mySpeed = b.mine().speed * (b.condition(true).status == Status.PARALYSIS ? 0.5 : 1);
        double foeSpeed = b.foe.speed * (b.foeCondition.status == Status.PARALYSIS ? 0.5 : 1);
        if (mySpeed >= foeSpeed) {
            attack(p, b, mine, true);
            if (b.foeHp > 0) attack(p, b, foeMove(b), false);
        } else {
            attack(p, b, foeMove(b), false);
            if (b.hp[b.active] > 0) attack(p, b, mine, true);
        }
        finishTurn(p, b);
    }

    public static void swap(ServerPlayerEntity p, int index) {
        Battle b = ACTIVE.get(p.getUuid());
        if (b == null || index < 0 || index >= b.team.size() || index == b.active || b.hp[index] <= 0) return;
        b.turn();
        boolean fainted = b.hp[b.active] <= 0;
        b.active = index;
        b.startMy = b.hp[index];
        spawnPartner(p, b);
        b.log.add("Вперёд, " + b.mine().title + "!");
        // Замена упавшего бойца не тратит ход.
        if (!fainted) attack(p, b, foeMove(b), false);
        finishTurn(p, b);
    }

    public static void useBall(ServerPlayerEntity p) {
        Battle b = ACTIVE.get(p.getUuid());
        if (b == null) return;
        if (b.trained()) { b.turn(); b.log.add("Чужих клаудмонов ловить нельзя!"); send(p); return; }
        if (!p.isCreative()) {
            var inv = p.getInventory();
            int slot = -1;
            for (int i = 0; i < inv.size(); i++)
                if (inv.getStack(i).isOf(CloudmonMod.CLOUDBALL)) { slot = i; break; }
            if (slot < 0) { b.turn(); b.log.add("Нет клаудболов!"); send(p); return; }
            inv.getStack(slot).decrement(1);
        }
        catchAttempt(p, b);
    }

    public static void usePotion(ServerPlayerEntity p) {
        Battle b = ACTIVE.get(p.getUuid());
        if (b == null || b.over || b.hp[b.active] <= 0) return;
        b.turn();
        int missing = b.member().maxHp() - b.hp[b.active];
        if (missing <= 0) { b.log.add("Здоровье уже полное."); send(p); return; }
        var inv = p.getInventory();
        // Большое зелье бережём для серьёзных ран, если есть обычное.
        boolean strong = inv.count(CloudmonMod.SUPER_POTION) > 0 && (missing > CloudmonMod.POTION.amount || inv.count(CloudmonMod.POTION) == 0);
        HealItem potion = strong ? CloudmonMod.SUPER_POTION : CloudmonMod.POTION;
        if (!p.isCreative() && !Menus.takeOne(p, potion)) { b.log.add("Нет зелий!"); send(p); return; }
        b.hp[b.active] = Math.min(b.member().maxHp(), b.hp[b.active] + potion.amount);
        b.log.add(b.mine().title + " выпил зелье.");
        b.event("heal", true, Element.GRASS.ordinal(), true);
        attack(p, b, foeMove(b), false);
        finishTurn(p, b);
    }

    /** Возвращает true, если клаудбол израсходован. */
    public static boolean ballHit(ServerPlayerEntity p, CloudmonEntity mon) {
        Battle b = ACTIVE.get(p.getUuid());
        if (b != null && b.wild == mon && !b.trained()) { catchAttempt(p, b); return true; }
        return false;
    }

    private static void catchAttempt(ServerPlayerEntity p, Battle b) {
        b.turn();
        TeamState state = TeamState.get(p.server);
        boolean full = b.team.size() >= 6;
        if (full && state.pc(p.getUuid()).size() >= 120) { b.log.add("Команда и ПК заполнены."); send(p); return; }
        particles(p, b.wild, ParticleTypes.CLOUD);
        double chance = 0.2 + 0.7 * (1.0 - (double) b.foeHp / b.foeMax());
        boolean ok = RNG.nextDouble() < chance;
        b.event("ball", true, 0, ok);
        if (ok) {
            reward(p, b, b.foeLevel * 4);
            TeamState.Member caught = new TeamState.Member(b.foe, b.foeLevel);
            caught.damage = caught.maxHp() - b.foeHp;
            if (full) {
                state.pc(p.getUuid()).add(caught);
                b.log.add(b.foe.title + " пойман и отправлен в ПК!");
            } else {
                b.team.add(caught);
                b.hp = Arrays.copyOf(b.hp, b.team.size());
                b.hp[b.hp.length - 1] = b.foeHp;
                b.log.add(b.foe.title + " пойман!");
            }
            state.markDirty();
            sound(p, SoundEvents.ENTITY_PLAYER_LEVELUP);
            b.wild.discard();
            b.over = true;
            send(p);
            end(p, true);
        } else {
            b.log.add(b.foe.title + " вырвался из клаудбола!");
            if (b.hp[b.active] > 0) attack(p, b, foeMove(b), false);
            finishTurn(p, b);
        }
    }

    private static void reward(ServerPlayerEntity p, Battle b, int xp) {
        TeamState.Member m = b.member();
        int before = m.maxHp();
        if (m.addXp(xp)) {
            if (b.hp[b.active] > 0) b.hp[b.active] += m.maxHp() - before;
            b.log.add(m.species.title + " достиг уровня " + m.level + "!");
            particles(p, b.partner, ParticleTypes.TOTEM_OF_UNDYING);
        } else b.log.add(m.species.title + " получил " + xp + " опыта.");
        String old = m.species.title;
        int oldMax = m.maxHp();
        if (m.evolve()) {
            if (b.hp[b.active] > 0) b.hp[b.active] += m.maxHp() - oldMax;
            b.log.add(old + " эволюционировал в " + m.species.title + "!");
            particles(p, b.partner, ParticleTypes.END_ROD);
            sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE);
        }
        TeamState.get(p.server).markDirty();
    }

    public static void run(ServerPlayerEntity p) {
        Battle b = current(p);
        if (b == null) return;
        b.log.add("Вы сбежали.");
        b.over = true;
        send(p);
        end(p, true);
    }

    private static void finishTurn(ServerPlayerEntity p, Battle b) {
        burn(p, b);
        if (b.foeHp <= 0) {
            b.log.add(b.foe.title + " повержен.");
            reward(p, b, b.foeLevel * (b.trained() ? 10 : 8));
            sound(p, SoundEvents.ENTITY_PLAYER_LEVELUP);
            if (b.trained() && !b.queue.isEmpty() && nextFoe(p, b, b.wild.getPos())) {
                b.log.add(b.trainer + " выпускает: " + b.foe.title + "!");
                if (b.hp[b.active] <= 0 && Arrays.stream(b.hp).noneMatch(h -> h > 0)) b.over = true;
            } else {
                if (b.trained()) victory(p, b);
                else b.log.add("Победа!");
                b.wild.discard();
                b.over = true;
            }
        } else if (b.hp[b.active] <= 0) {
            if (Arrays.stream(b.hp).anyMatch(h -> h > 0)) b.log.add(b.mine().title + " без сил. Выберите другого!");
            else { b.log.add("Все ваши клаудмоны без сил..."); b.over = true; }
        }
        send(p);
        if (b.over) end(p, true);
    }

    private static void victory(ServerPlayerEntity p, Battle b) {
        var inv = p.getInventory();
        if (b.gym == null) {
            if (b.npc != null) b.npc.restUntil = b.npc.getWorld().getTime() + 24000;
            inv.offerOrDrop(new ItemStack(CloudmonMod.CLOUDBALL, 3));
            inv.offerOrDrop(new ItemStack(CloudmonMod.POTION, 2));
            b.log.add("Тренер побеждён! Награда: клаудболы и зелья.");
            return;
        }
        TeamState state = TeamState.get(p.server);
        int bit = 1 << b.gym.ordinal();
        if ((state.badges(p.getUuid()) & bit) != 0) { b.log.add(b.trainer + " повержен снова!"); return; }
        state.addBadge(p.getUuid(), bit);
        inv.offerOrDrop(new ItemStack(CloudmonMod.STONES.get(b.gym.element)));
        inv.offerOrDrop(new ItemStack(CloudmonMod.CLOUDBALL, 5));
        inv.offerOrDrop(new ItemStack(CloudmonMod.SUPER_POTION, 2));
        b.log.add("Получен значок: " + b.gym.element.title() + "!");
        Chat.say(p, "Значок «" + b.gym.element.title() + "» ваш! В награду камень этого типа, клаудболы и зелья.", Formatting.GOLD);
    }

    /** Урон от ожога в конце хода. */
    private static void burn(ServerPlayerEntity p, Battle b) {
        if (b.foeHp > 0 && b.foeCondition.status == Status.BURN) {
            b.foeHp = Math.max(0, b.foeHp - Math.max(1, b.foeMax() / 12));
            b.log.add(b.foe.title + " страдает от ожога.");
            b.event("burn", false, Element.FIRE.ordinal(), true);
        }
        if (b.hp[b.active] > 0 && b.condition(true).status == Status.BURN) {
            b.hp[b.active] = Math.max(0, b.hp[b.active] - Math.max(1, b.member().maxHp() / 12));
            b.log.add(b.mine().title + " страдает от ожога.");
            b.event("burn", true, Element.FIRE.ordinal(), true);
        }
    }

    /** true, если из-за состояния боец пропускает ход. */
    private static boolean skips(Battle b, boolean byPlayer) {
        Condition c = b.condition(byPlayer);
        String name = (byPlayer ? b.mine() : b.foe).title;
        switch (c.status) {
            case SLEEP -> {
                if (c.turns-- > 0) { b.log.add(name + " спит."); return true; }
                c.status = Status.NONE;
                b.log.add(name + " проснулся!");
            }
            case FREEZE -> {
                if (RNG.nextInt(100) >= 35) { b.log.add(name + " заморожен."); return true; }
                c.status = Status.NONE;
                b.log.add(name + " оттаял!");
            }
            case PARALYSIS -> {
                if (RNG.nextInt(100) < 25) { b.log.add(name + " парализован и не может двигаться."); return true; }
            }
            default -> { }
        }
        return false;
    }

    /** Некоторые типы атак могут наложить состояние. */
    private static void inflict(Battle b, Element element, boolean onPlayer) {
        Status status;
        int chance;
        switch (element) {
            case FIRE -> { status = Status.BURN; chance = 20; }
            case ICE -> { status = Status.FREEZE; chance = 15; }
            case ELECTRIC -> { status = Status.PARALYSIS; chance = 20; }
            case DARK -> { status = Status.SLEEP; chance = 15; }
            default -> { return; }
        }
        Condition c = b.condition(onPlayer);
        if (c.status != Status.NONE || RNG.nextInt(100) >= chance) return;
        c.status = status;
        c.turns = 1 + RNG.nextInt(2);
        b.log.add((onPlayer ? b.mine() : b.foe).title + ": " + status.title + "!");
    }

    private static Move foeMove(Battle b) {
        List<Move> options = new ArrayList<>(b.foe.moves);
        if (b.foeHp > b.foeMax() / 2) options.removeIf(m -> m.heal() > 0);
        return options.get(RNG.nextInt(options.size()));
    }

    private static void attack(ServerPlayerEntity p, Battle b, Move m, boolean byPlayer) {
        Species user = byPlayer ? b.mine() : b.foe;
        Species target = byPlayer ? b.foe : b.mine();
        String head = user.title + ": " + m.name();
        if (skips(b, byPlayer)) { b.event("skip", byPlayer, m.element().ordinal(), false); return; }
        if (RNG.nextInt(100) >= m.accuracy()) { b.log.add(head + " — мимо!"); b.event("miss", byPlayer, m.element().ordinal(), false); return; }
        if (m.heal() > 0) {
            if (byPlayer) b.hp[b.active] = Math.min(b.member().maxHp(), b.hp[b.active] + m.heal());
            else b.foeHp = Math.min(b.foeMax(), b.foeHp + m.heal());
            b.log.add(head + " — лечение +" + m.heal());
            b.event("heal", byPlayer, m.element().ordinal(), true);
            particles(p, byPlayer ? b.partner : b.wild, ParticleTypes.HEART);
            return;
        }
        double mult = target.weakness(m.element());
        int damage = (int) Math.round(m.power() * TeamState.Member.power(byPlayer ? b.member().level : b.foeLevel) * mult * (0.85 + RNG.nextDouble() * 0.15));
        // Надетый камень усиливает атаки своего типа.
        if (byPlayer && b.member().wears(m.element())) damage = (int) Math.round(damage * STONE_BONUS);
        if (byPlayer) b.foeHp = Math.max(0, b.foeHp - damage);
        else b.hp[b.active] = Math.max(0, b.hp[b.active] - damage);
        b.log.add(head + " — " + damage + (mult > 1 ? " (сильно!)" : mult < 1 ? " (слабо)" : ""));
        b.event("attack", byPlayer, m.element().ordinal(), true);
        if ((byPlayer ? b.foeHp : b.hp[b.active]) > 0) inflict(b, m.element(), !byPlayer);
        trail(p, byPlayer ? b.partner : b.wild, byPlayer ? b.wild : b.partner, ParticleTypes.CLOUD);
        particles(p, byPlayer ? b.wild : b.partner, switch (m.element()) {
            case FIRE -> ParticleTypes.FLAME;
            case WATER -> ParticleTypes.SPLASH;
            case GRASS -> ParticleTypes.HAPPY_VILLAGER;
            case ELECTRIC -> ParticleTypes.ELECTRIC_SPARK;
            case NORMAL -> ParticleTypes.CRIT;
            case ICE -> ParticleTypes.SNOWFLAKE;
            case ROCK -> ParticleTypes.POOF;
            case FIGHT -> ParticleTypes.EXPLOSION;
            case DARK -> ParticleTypes.SMOKE;
            case CHARM -> ParticleTypes.HEART;
        });
        sound(p, SoundEvents.ENTITY_PLAYER_ATTACK_STRONG);
    }

    private static void sound(ServerPlayerEntity p, SoundEvent event) {
        p.getServerWorld().playSound(null, p.getX(), p.getY(), p.getZ(), event, SoundCategory.PLAYERS, 0.8f, 1f);
    }

    private static void particles(ServerPlayerEntity p, CloudmonEntity at, ParticleEffect effect) {
        if (at != null) p.getServerWorld().spawnParticles(effect, at.getX(), at.getY() + 0.7, at.getZ(), 25, 0.3, 0.3, 0.3, 0.05);
    }

    private static void trail(ServerPlayerEntity p, CloudmonEntity from, CloudmonEntity to, ParticleEffect effect) {
        if (from == null || to == null) return;
        for (int i = 1; i < 10; i++) {
            double t = i / 10.0;
            p.getServerWorld().spawnParticles(effect, from.getX() + (to.getX() - from.getX()) * t,
                from.getY() + 0.7 + (to.getY() - from.getY()) * t, from.getZ() + (to.getZ() - from.getZ()) * t,
                1, 0.02, 0.02, 0.02, 0.0);
        }
    }

    private static void end(ServerPlayerEntity p, boolean resummon) {
        Battle b = ACTIVE.get(p.getUuid());
        if (b == null) return;
        boolean wasOut = b.wasOut;
        drop(p.getUuid());
        Menus.sync(p);
        if (resummon && wasOut) Companions.summon(p);
    }

    public static void drop(UUID id) {
        Battle b = ACTIVE.remove(id);
        if (b == null) return;
        if (b.partner != null) b.partner.discard();
        if (b.wild.temporary) b.wild.discard();
        else if (!b.wild.isRemoved()) {
            b.wild.inBattle = false;
            b.wild.setAiDisabled(false);
        }
    }

    public static void endAll() {
        for (UUID id : new ArrayList<>(ACTIVE.keySet())) drop(id);
    }

    public static void tick(MinecraftServer server) {
        for (UUID id : new ArrayList<>(ACTIVE.keySet())) {
            Battle b = ACTIVE.get(id);
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            if (p == null || !p.isAlive() || b.wild.isRemoved()
                    || p.getWorld() != b.wild.getWorld() || p.distanceTo(b.wild) > 24) {
                drop(id);
                if (p != null) {
                    NbtCompound data = new NbtCompound();
                    data.putString("screen", "close");
                    ServerPlayNetworking.send(p, new Net.State(data));
                    Chat.say(p, "Бой прерван.", Formatting.GRAY);
                }
            }
        }
    }
}
