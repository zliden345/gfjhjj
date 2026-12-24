package com.cloudmon;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import java.util.*;

public final class Menus {
    public static void open(ServerPlayerEntity p) {
        if (Battles.busy(p.getUuid())) { Battles.send(p); return; }
        List<TeamState.Member> team = TeamState.get(p.server).team(p.getUuid());
        for (int i = 0; i < team.size(); i++) {
            if (!team.get(i).pending()) continue;
            NbtCompound learn = new NbtCompound();
            learn.putString("screen", "learn");
            learn.put("team", TeamState.write(team));
            learn.putInt("index", i);
            ServerPlayNetworking.send(p, new Net.State(learn));
            return;
        }
        NbtCompound data = new NbtCompound();
        data.putString("screen", team.isEmpty() ? "starter" : "team");
        data.put("team", TeamState.write(team));
        data.putBoolean("out", Companions.isOut(p.getUuid()));
        ServerPlayNetworking.send(p, new Net.State(data));
    }

    /** Обновляет панель команды на экране игрока. */
    public static void sync(ServerPlayerEntity p) {
        NbtCompound data = new NbtCompound();
        data.putString("screen", "hud");
        data.put("team", TeamState.write(TeamState.get(p.server).team(p.getUuid())));
        ServerPlayNetworking.send(p, new Net.State(data));
    }

    /** Надевает камень или снимает уже надетый; снятый камень возвращается в инвентарь. */
    private static boolean toggleStone(ServerPlayerEntity p, TeamState state, TeamState.Member m, Element element) {
        Species evolved = m.species.stoneEvolution(element);
        if (evolved != null) return evolveWithStone(p, state, m, evolved, element);
        if (!m.species.elements().contains(element)) {
            Chat.say(p, m.species.title + " не может носить камень типа «" + element.title() + "».", Formatting.RED);
            return false;
        }
        StoneItem item = CloudmonMod.STONES.get(element);
        int bit = 1 << element.ordinal();
        if (m.wears(element)) {
            m.stones &= ~bit;
            if (!p.isCreative()) p.getInventory().offerOrDrop(new ItemStack(item));
        } else {
            if (!p.isCreative() && !takeOne(p, item)) {
                Chat.say(p, "В инвентаре нет камня типа «" + element.title() + "».", Formatting.GOLD);
                return false;
            }
            m.stones |= bit;
        }
        state.markDirty();
        sync(p);
        Companions.refresh(p);
        return false;
    }

    /** Эволюция камнем: камень остаётся на клаудмоне как аксессуар. */
    private static boolean evolveWithStone(ServerPlayerEntity p, TeamState state, TeamState.Member m,
                                           Species evolved, Element element) {
        if (m.level < m.species.evolveLevel()) {
            Chat.say(p, m.species.title + " сможет эволюционировать с " + m.species.evolveLevel() + " уровня.", Formatting.GOLD);
            return false;
        }
        if (!p.isCreative() && !takeOne(p, CloudmonMod.STONES.get(element))) {
            Chat.say(p, "В инвентаре нет камня типа «" + element.title() + "».", Formatting.GOLD);
            return false;
        }
        String old = m.species.title;
        m.evolveInto(evolved);
        m.stones |= 1 << element.ordinal();
        state.markDirty();
        sync(p);
        // Модель другая, поэтому призванного клаудмона выпускаем заново.
        if (Companions.isOut(p.getUuid())) Companions.summon(p);
        Chat.say(p, old + " эволюционировал в " + evolved.title + "!", Formatting.LIGHT_PURPLE);
        return true;
    }

    static boolean takeOne(ServerPlayerEntity p, Item item) {
        var inventory = p.getInventory();
        for (int i = 0; i < inventory.size(); i++) {
            if (!inventory.getStack(i).isOf(item)) continue;
            inventory.getStack(i).decrement(1);
            return true;
        }
        return false;
    }

    /** Правый клик камнем по своему призванному клаудмону. */
    public static void wearInHand(ServerPlayerEntity p, Element element) {
        TeamState state = TeamState.get(p.server);
        List<TeamState.Member> team = state.team(p.getUuid());
        if (Battles.busy(p.getUuid()) || team.isEmpty()) return;
        TeamState.Member m = team.get(0);
        if (m.wears(element)) {
            Chat.say(p, "Этот камень уже надет. Снять его можно в ПК.", Formatting.GRAY);
            return;
        }
        if (toggleStone(p, state, m, element)) open(p);
        else if (m.wears(element)) Chat.say(p, m.species.title + " надел камень!", Formatting.GREEN);
    }

    private static void changed(ServerPlayerEntity p, TeamState state) {
        state.markDirty();
        Companions.recall(p.getUuid());
        sync(p);
        pc(p);
    }

    public static void pc(ServerPlayerEntity p) {
        TeamState state = TeamState.get(p.server);
        NbtCompound data = new NbtCompound();
        data.putString("screen", "pc");
        data.put("team", TeamState.write(state.team(p.getUuid())));
        data.put("pc", TeamState.write(state.pc(p.getUuid())));
        ServerPlayNetworking.send(p, new Net.State(data));
    }

    public static void stats(ServerPlayerEntity p) {
        List<TeamState.Member> team = TeamState.get(p.server).team(p.getUuid());
        if (team.isEmpty()) return;
        NbtCompound data = new NbtCompound();
        data.putString("screen", "stats");
        data.put("team", TeamState.write(team));
        ServerPlayNetworking.send(p, new Net.State(data));
    }

    public static void pedia(ServerPlayerEntity p) {
        TeamState state = TeamState.get(p.server);
        Set<String> caught = new LinkedHashSet<>();
        List<TeamState.Member> all = new ArrayList<>(state.team(p.getUuid()));
        all.addAll(state.pc(p.getUuid()));
        // Эволюция означает, что и прошлая форма была поймана.
        for (TeamState.Member m : all)
            for (Species s = m.species; s != null; s = s.base) caught.add(s.id);
        NbtCompound data = new NbtCompound();
        data.putString("screen", "pedia");
        data.putString("seen", String.join(",", state.seen(p.getUuid())));
        data.putString("caught", String.join(",", caught));
        ServerPlayNetworking.send(p, new Net.State(data));
    }

    /** Арена, у которой игрок открыл список лидеров. */
    private static final Map<UUID, BlockPos> ARENAS = new HashMap<>();

    public static void arena(ServerPlayerEntity p, BlockPos pos) {
        ARENAS.put(p.getUuid(), pos.toImmutable());
        NbtCompound data = new NbtCompound();
        data.putString("screen", "arena");
        data.putInt("badges", TeamState.get(p.server).badges(p.getUuid()));
        ServerPlayNetworking.send(p, new Net.State(data));
    }

    /** Возвращает true, если предмет лечения потрачен. */
    public static boolean heal(ServerPlayerEntity p, HealItem item) {
        if (Battles.busy(p.getUuid())) {
            Chat.say(p, "В бою используйте кнопку «Зелье».", Formatting.GRAY);
            return false;
        }
        TeamState state = TeamState.get(p.server);
        TeamState.Member target = null;
        for (TeamState.Member m : state.team(p.getUuid())) {
            if (item.revive ? !m.fainted : m.fainted || m.damage <= 0) continue;
            if (target == null || m.damage > target.damage) target = m;
        }
        if (target == null) {
            Chat.say(p, item.revive ? "Все клаудмоны в сознании." : "Лечить некого: все здоровы или без сил.", Formatting.GRAY);
            return false;
        }
        if (item.revive) {
            target.fainted = false;
            target.damage = target.maxHp() / 2;
        } else target.damage = Math.max(0, target.damage - item.amount);
        state.markDirty();
        sync(p);
        Chat.say(p, target.species.title + ": здоровье " + target.hp() + "/" + target.maxHp(), Formatting.GREEN);
        return true;
    }

    public static void handle(ServerPlayerEntity p, String type, int arg) {
        TeamState state = TeamState.get(p.server);
        List<TeamState.Member> team = state.team(p.getUuid());
        switch (type) {
            case "menu" -> open(p);
            case "summon" -> Companions.toggle(p);
            case "toggle" -> { Companions.toggle(p); open(p); }
            case "starter" -> {
                if (!team.isEmpty() || arg < 0 || arg >= 4) return;
                team.add(new TeamState.Member(Species.values()[arg], 5));
                sync(p);
                state.markDirty();
                p.getInventory().offerOrDrop(new ItemStack(CloudmonMod.CLOUDBALL, 10));
                p.getInventory().offerOrDrop(new ItemStack(CloudmonMod.HEALER));
                p.getInventory().offerOrDrop(new ItemStack(CloudmonMod.PC));
                Chat.say(p, "Выбран " + team.get(0).species.title + "! R — призвать, G — меню.", Formatting.GREEN);
                Companions.summon(p);
                open(p);
            }
            case "select" -> {
                if (Battles.busy(p.getUuid()) || arg < 0 || arg >= team.size()) return;
                Collections.swap(team, 0, arg);
                sync(p);
                state.markDirty();
                if (Companions.isOut(p.getUuid())) Companions.summon(p);
                open(p);
            }
            case "learn" -> {
                int i = arg / 10, slot = arg % 10;
                if (i < 0 || i >= team.size() || !team.get(i).pending()) return;
                TeamState.Member m = team.get(i);
                int chosen = slot >= 0 && slot < 4 ? slot : -1;
                if (m.slot == -2) m.slot = chosen;
                else m.slot2 = chosen == m.slot ? -1 : chosen;
                state.markDirty();
                sync(p);
                open(p);
            }
            case "ride" -> Companions.ride(p);
            // Стрелки в игре: 1 — следующий клаудмон, 0 — предыдущий.
            case "cycle" -> {
                if (Battles.busy(p.getUuid()) || team.size() < 2) return;
                Collections.rotate(team, arg == 1 ? -1 : 1);
                state.markDirty();
                sync(p);
                if (Companions.isOut(p.getUuid())) Companions.summon(p);
                TeamState.Member first = team.get(0);
                p.sendMessage(Text.literal("Активный: " + first.species.title + " (ур. " + first.level + ")"), true);
            }
            // Кнопки в ПК: arg = номер * 10 + направление (0 вверх, 1 вниз).
            case "shift" -> {
                int from = arg / 10, to = from + (arg % 10 == 0 ? -1 : 1);
                if (Battles.busy(p.getUuid()) || arg < 0 || from >= team.size() || to < 0 || to >= team.size()) return;
                Collections.swap(team, from, to);
                state.markDirty();
                sync(p);
                if ((from == 0 || to == 0) && Companions.isOut(p.getUuid())) Companions.summon(p);
                pc(p);
            }
            case "deposit" -> {
                if (Battles.busy(p.getUuid()) || team.size() <= 1 || arg < 0 || arg >= team.size()) return;
                if (state.pc(p.getUuid()).size() >= 120) return;
                state.pc(p.getUuid()).add(team.remove(arg));
                changed(p, state);
            }
            case "withdraw" -> {
                List<TeamState.Member> box = state.pc(p.getUuid());
                if (Battles.busy(p.getUuid()) || team.size() >= 6 || arg < 0 || arg >= box.size()) return;
                team.add(box.remove(arg));
                changed(p, state);
            }
            case "swapPc" -> {
                List<TeamState.Member> box = state.pc(p.getUuid());
                int t = arg / 1000, c = arg % 1000;
                if (Battles.busy(p.getUuid()) || t < 0 || t >= team.size() || c >= box.size()) return;
                team.set(t, box.set(c, team.get(t)));
                changed(p, state);
            }
            case "stone" -> {
                // arg = (команда 0 / ПК 1) * 10000 + номер клаудмона * 10 + номер типа
                List<TeamState.Member> from = arg / 10000 == 1 ? state.pc(p.getUuid()) : team;
                int index = arg % 10000 / 10, element = arg % 10;
                if (Battles.busy(p.getUuid()) || arg < 0 || index >= from.size() || element >= Element.values().length) return;
                // После эволюции сразу предлагаем новую атаку (для команды).
                if (toggleStone(p, state, from.get(index), Element.values()[element]) && from == team) open(p);
                else pc(p);
            }
            case "pedia" -> { if (!Battles.busy(p.getUuid())) pedia(p); }
            case "gym" -> {
                BlockPos pos = ARENAS.get(p.getUuid());
                // Вызвать лидера можно только стоя рядом с самой ареной.
                if (pos == null || arg < 0 || arg >= Gyms.values().length || !pos.isWithinDistance(p.getPos(), 8)
                        || !p.getWorld().getBlockState(pos).isOf(CloudmonMod.ARENA_BLOCK)) return;
                Battles.startGym(p, Gyms.values()[arg]);
            }
            case "potion" -> Battles.usePotion(p);
            case "move" -> Battles.move(p, arg);
            case "switch" -> Battles.swap(p, arg);
            case "ball" -> Battles.useBall(p);
            case "run" -> Battles.run(p);
        }
    }
}
