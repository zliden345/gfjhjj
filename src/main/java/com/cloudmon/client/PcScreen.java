package com.cloudmon.client;

import com.cloudmon.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import java.util.*;

/** ПК: слева команда, в центре хранилище, справа выбранный клаудмон. */
class PcScreen extends BaseScreen {
    private static final int PAGE = 12, COLUMNS = 4, SLOT_H = 31, CELL_H = 61;

    private static int page = 0;
    private static int selected = 0;
    private static boolean inBox = false, swapping = false;

    private final List<TeamState.Member> team, box;
    private final Map<ButtonWidget, Element> stoneButtons = new LinkedHashMap<>();
    private int teamX, gridX, infoX, top, teamW, cellW, gridW, infoW;

    PcScreen(NbtCompound data) {
        super("ПК клаудмонов");
        team = TeamState.read((NbtList) data.get("team"));
        box = TeamState.read((NbtList) data.get("pc"));
        page = Math.min(page, pages() - 1);
        if (inBox && selected >= box.size()) selected = box.size() - 1;
        if (!inBox && selected >= team.size()) selected = team.size() - 1;
        if (selected < 0) { inBox = false; selected = 0; }
        swapping = false;
    }

    private int pages() { return Math.max(1, (box.size() + PAGE - 1) / PAGE); }

    private TeamState.Member current() {
        List<TeamState.Member> list = inBox ? box : team;
        return selected >= 0 && selected < list.size() ? list.get(selected) : null;
    }

    private static void send(String action, int arg) {
        ClientPlayNetworking.send(new Net.Action(action, arg));
    }

    private ButtonWidget add(String label, int x, int y, int w, boolean active, Runnable run) {
        var b = addDrawableChild(ButtonWidget.builder(Text.literal(label), widget -> run.run()).dimensions(x, y, w, 20).build());
        b.active = active;
        return b;
    }

    private void layout() {
        boolean narrow = width < 420;
        teamW = narrow ? 70 : 100;
        infoW = narrow ? 92 : 112;
        gridW = Math.min(206, width - 8 - teamW - infoW - 8);
        cellW = (gridW - (COLUMNS - 1) * 2) / COLUMNS;
        gridW = cellW * COLUMNS + (COLUMNS - 1) * 2;
        teamX = (width - teamW - gridW - infoW - 8) / 2;
        gridX = teamX + teamW + 4;
        infoX = gridX + gridW + 4;
        top = Math.max(14, (height - 210) / 2 + 2);
    }

    @Override
    protected void init() {
        layout();
        stoneButtons.clear();
        int bottom = top + 190;
        TeamState.Member m = current();
        add("<", gridX, bottom, 30, page > 0, () -> { page--; clearAndInit(); });
        add(">", gridX + gridW - 30, bottom, 30, page + 1 < pages(), () -> { page++; clearAndInit(); });
        add("Закрыть", infoX, bottom, infoW, true, this::close);
        add(swapping ? "Отмена" : "Поменять", teamX, bottom, teamW, m != null && !box.isEmpty(), () -> {
            swapping = !swapping;
            clearAndInit();
        });
        if (m == null) return;

        if (inBox) add("В команду", infoX + 3, top + 165, infoW - 6, team.size() < 6, () -> {
            inBox = false;
            int moved = selected;
            selected = team.size();
            send("withdraw", moved);
        });
        else {
            add("▲", infoX + 3, top + 165, 18, selected > 0, () -> shift(-1));
            add("В ПК", infoX + 23, top + 165, infoW - 46, team.size() > 1, () -> send("deposit", selected));
            add("▼", infoX + infoW - 21, top + 165, 18, selected < team.size() - 1, () -> shift(1));
        }

        List<Element> elements = new ArrayList<>(m.species.elements());
        // Камни эволюции появляются, когда дорос уровень.
        if (m.level >= m.species.evolveLevel())
            for (Element element : Element.values())
                if (m.species.stoneEvolution(element) != null) elements.add(element);
        int w = (infoW - 6 - (elements.size() - 1) * 2) / elements.size();
        for (int i = 0; i < elements.size(); i++) {
            Element element = elements.get(i);
            var b = add("", infoX + 3 + i * (w + 2), top + 143, w, true,
                () -> send("stone", (inBox ? 10000 : 0) + selected * 10 + element.ordinal()));
            String name = CloudmonMod.STONES.get(element).getName().getString();
            Species evolved = m.species.stoneEvolution(element);
            b.setTooltip(Tooltip.of(Text.literal(evolved != null ? "Эволюция в " + evolved.title + ": " + name : m.wears(element)
                ? "Снять: " + name : "Надеть: " + name + " (+10% к атакам: " + element.title() + ")")));
            stoneButtons.put(b, element);
        }
    }

    /** Передвигает выбранного клаудмона по команде. */
    private void shift(int direction) {
        int to = selected + direction;
        if (inBox || to < 0 || to >= team.size()) return;
        int from = selected;
        selected = to;
        send("shift", from * 10 + (direction < 0 ? 0 : 1));
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (!inBox && (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN)) {
            shift(key == GLFW.GLFW_KEY_UP ? -1 : 1);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** Что под курсором: {0 команда / 1 ПК, номер} или null. */
    private int[] at(double mx, double my) {
        if (mx >= teamX && mx < teamX + teamW && my >= top && my < top + 6 * SLOT_H) {
            int i = (int) (my - top) / SLOT_H;
            return i < team.size() ? new int[] {0, i} : null;
        }
        if (mx >= gridX && mx < gridX + gridW && my >= top && my < top + 3 * CELL_H) {
            int i = page * PAGE + (int) (my - top) / CELL_H * COLUMNS + (int) (mx - gridX) / (cellW + 2);
            return i < box.size() ? new int[] {1, i} : null;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        int[] hit = at(mx, my);
        if (hit == null || button != 0) return false;
        client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1f));
        boolean clickedBox = hit[0] == 1;
        if (swapping && clickedBox != inBox) {
            int t = clickedBox ? selected : hit[1], c = clickedBox ? hit[1] : selected;
            swapping = false;
            send("swapPc", t * 1000 + c);
            return true;
        }
        // Shift + клик сразу переносит между командой и ПК.
        if (hasShiftDown()) {
            if (clickedBox && team.size() < 6) send("withdraw", hit[1]);
            else if (!clickedBox && team.size() > 1) send("deposit", hit[1]);
        }
        inBox = clickedBox;
        selected = hit[1];
        swapping = false;
        clearAndInit();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        int next = Math.max(0, Math.min(pages() - 1, page - (int) Math.signum(vertical)));
        if (next == page) return false;
        page = next;
        clearAndInit();
        return true;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        super.renderBackground(ctx, mx, my, delta);
        int[] hover = at(mx, my);
        for (int i = 0; i < 6; i++)
            slot(ctx, teamX, top + i * SLOT_H, teamW, SLOT_H - 2,
                i < team.size() ? team.get(i) : null, !inBox && selected == i,
                hover != null && hover[0] == 0 && hover[1] == i, swapping && inBox);
        for (int cell = 0; cell < PAGE; cell++) {
            int i = page * PAGE + cell;
            slot(ctx, gridX + cell % COLUMNS * (cellW + 2), top + cell / COLUMNS * CELL_H, cellW, CELL_H - 2,
                i < box.size() ? box.get(i) : null, inBox && selected == i,
                hover != null && hover[0] == 1 && hover[1] == i, swapping && !inBox);
        }
        TeamState.Member m = current();
        panel(ctx, infoX, top, infoW, 188, m == null ? 0xFF667799 : color(m.species.element));
    }

    private void slot(DrawContext ctx, int x, int y, int w, int h, TeamState.Member m,
                      boolean chosen, boolean hover, boolean target) {
        int border = chosen ? 0xFFFFFFFF : target && m != null ? 0xFFFFDD44 : hover ? 0xFF99BBEE : 0xFF334055;
        ctx.fill(x, y, x + w, y + h, border);
        ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, m == null ? 0xC00C1018 : chosen ? 0xF02C4470 : 0xF0182030);
        if (m != null) ctx.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, color(m.species.element));
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        TeamState.Member m = current();
        // Инвентарь приходит с сервера чуть позже экрана, поэтому проверяем каждый кадр.
        stoneButtons.forEach((b, element) -> b.active = m != null && (m.wears(element) || client.player.isCreative()
            || client.player.getInventory().count(CloudmonMod.STONES.get(element)) > 0));
        super.render(ctx, mx, my, delta);
        ctx.drawTextWithShadow(textRenderer, "Команда " + team.size() + "/6", teamX, top - 11, 0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "ПК: " + box.size() + "/120", gridX, top - 11, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, (page + 1) + " / " + pages(), gridX + gridW / 2, top + 196, 0xFFFFFF);
        if (swapping) ctx.drawCenteredTextWithShadow(textRenderer,
            inBox ? "Выберите кого-то из команды" : "Выберите кого-то из ПК", width / 2, top + 213, 0xFFFF88);

        for (int i = 0; i < team.size(); i++) {
            TeamState.Member t = team.get(i);
            int y = top + i * SLOT_H;
            Previews.draw(ctx, t.species, t.stones, teamX + 2, y + 1, 30, SLOT_H - 6, 14, mx, my);
            if (teamW >= 90) {
                ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(t.species.title, teamW - 36), teamX + 34, y + 4, 0xFFFFFF);
                ctx.drawTextWithShadow(textRenderer, "Ур." + t.level + (t.fainted ? " ✖" : ""), teamX + 34, y + 15, 0xBBDDFF);
            } else ctx.drawTextWithShadow(textRenderer, "Ур." + t.level, teamX + 34, y + 15, t.fainted ? 0xFF5555 : 0xFFFFFF);
            TypeIcons.row(ctx, t.species.elements(), teamX + teamW - TypeIcons.width(t.species.elements()) - 3,
                teamW >= 90 ? y + 15 : y + 3);
        }
        for (int i = page * PAGE; i < Math.min(box.size(), (page + 1) * PAGE); i++) {
            TeamState.Member b = box.get(i);
            int cell = i - page * PAGE;
            int x = gridX + cell % COLUMNS * (cellW + 2), y = top + cell / COLUMNS * CELL_H;
            Previews.draw(ctx, b.species, b.stones, x + 2, y + 2, cellW - 4, CELL_H - 17, 19, mx, my);
            ctx.drawCenteredTextWithShadow(textRenderer, "Ур." + b.level, x + cellW / 2, y + CELL_H - 14,
                b.fainted ? 0xFF5555 : 0xFFFFFF);
            // Значки выше модели по глубине, чтобы она их не закрывала.
            ctx.getMatrices().push();
            ctx.getMatrices().translate(0, 0, 200);
            TypeIcons.row(ctx, b.species.elements(), x + 2, y + 2);
            ctx.getMatrices().pop();
        }
        if (m != null) info(ctx, m, mx, my);
    }

    private void info(DrawContext ctx, TeamState.Member m, int mx, int my) {
        int x = infoX + 4, w = infoW - 8, middle = infoX + infoW / 2;
        ctx.drawCenteredTextWithShadow(textRenderer, m.species.title, middle, top + 4, color(m.species.element));
        TypeIcons.row(ctx, m.species.elements(), middle - TypeIcons.width(m.species.elements()) / 2, top + 14);
        Previews.draw(ctx, m.species, m.stones, x, top + 24, w, 64, 30, mx, my);
        ctx.drawCenteredTextWithShadow(textRenderer, "Ур." + m.level + "  " + m.hp() + "/" + m.maxHp(), middle, top + 90, 0xAAFFAA);
        List<Move> moves = m.moves();
        for (int i = 0; i < moves.size(); i++) {
            TypeIcons.draw(ctx, moves.get(i).element(), x, top + 100 + i * 10);
            ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(moves.get(i).name(), w - 11),
                x + 11, top + 101 + i * 10, color(moves.get(i).element()));
        }
        stoneButtons.forEach((b, element) -> {
            int cx = b.getX() + b.getWidth() / 2;
            // На узких кнопках (четыре камня у Фейр) помещается только значок.
            boolean small = b.getWidth() < 30;
            ctx.drawItem(new ItemStack(CloudmonMod.STONES.get(element)), cx - (small ? 8 : 12), b.getY() + 2);
            if (!small) ctx.drawTextWithShadow(textRenderer, m.wears(element) ? "✔" : "+", cx + 6, b.getY() + 6,
                m.wears(element) ? 0x66FF66 : b.active ? 0xFFFFFF : 0x777777);
        });
    }
}
