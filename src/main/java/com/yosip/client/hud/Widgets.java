package com.yosip.client.hud;

import com.yosip.client.YosipClient;
import com.yosip.client.core.Module;
import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.misc.ModuleList;
import com.yosip.client.module.render.TargetHUD;
import net.minecraft.entity.LivingEntity;
import com.yosip.client.ui.Draw;
import com.yosip.client.ui.Theme;
import com.yosip.client.util.Notifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The larger HUD elements. */
final class Widgets {
    private static final MinecraftClient MC = MinecraftClient.getInstance();

    private Widgets() {}

    private static int back(float fade) { return Theme.argb(Theme.BACKGROUND, Theme.settings().hudOpacity.f() * fade); }

    static final class Watermark extends HudElement {
        Watermark() { super("Yosip Client", 0f, 0f); }

        @Override public void render(DrawContext ctx, boolean preview) {
            int first = Draw.boldWidth("Yosip"), second = Draw.boldWidth(" Client");
            String version = YosipClient.VERSION;
            width = first + second + Draw.width(version) + 22;
            height = 18;
            int px = left(ctx.getScaledWindowWidth()), py = top(ctx.getScaledWindowHeight());
            Draw.rect(ctx, px, py, width, height, 6, back(1));
            Draw.rect(ctx, px + 4, py + 4, 2.5f, 10, 1, Theme.argb(Theme.accent(), 1));
            Draw.bold(ctx, "Yosip", px + 10, py + 5, Theme.argb(Theme.accent(), 1));
            Draw.bold(ctx, " Client", px + 10 + first, py + 5, Theme.argb(Theme.TEXT, 1));
            Draw.text(ctx, version, px + 16 + first + second, py + 5, Theme.argb(Theme.MUTED, 1));
        }
    }

    static final class Modules extends HudElement {
        Modules() { super("ModuleList", 1f, 0f); }

        @Override public void render(DrawContext ctx, boolean preview) {
            ModuleList options = ModuleManager.get(ModuleList.class);
            List<String[]> rows = new ArrayList<>();
            if (options.isEnabled()) {
                Comparator<Module> order = switch (options.sort.get()) {
                    case "Name" -> Comparator.comparing(m -> m.name);
                    case "Category" -> Comparator.<Module, Integer>comparing(m -> m.category.ordinal()).thenComparing(m -> m.name);
                    default -> Comparator.comparingInt(m -> -(Draw.width(m.name) + extra(options, m)));
                };
                ModuleManager.all().stream()
                        .filter(m -> m.isEnabled() && !(m instanceof ModuleList))
                        .sorted(order)
                        .forEach(m -> rows.add(new String[]{m.name, options.suffix.get() ? m.suffix() : null}));
            }
            if (rows.isEmpty() && preview) rows.add(new String[]{"ModuleList", null});
            int max = 0;
            for (String[] r : rows) max = Math.max(max, Draw.width(r[0]) + (r[1] == null ? 0 : Draw.width(" " + r[1])));
            width = max + 10;
            height = Math.max(1, rows.size()) * 12;
            int sw = ctx.getScaledWindowWidth(), px = left(sw), py = top(ctx.getScaledWindowHeight());
            boolean alignRight = x > 0.5f;
            for (String[] r : rows) {
                int w = Draw.width(r[0]) + (r[1] == null ? 0 : Draw.width(" " + r[1])) + 10;
                int rx = alignRight ? px + width - w : px;
                if (options.background.get()) {
                    Draw.rect(ctx, rx, py, w, 12, 0, back(1));
                    Draw.rect(ctx, alignRight ? rx + w - 1.5f : rx, py, 1.5f, 12, 0, Theme.argb(Theme.accent(), 1));
                }
                Draw.text(ctx, r[0], rx + 4, py + 2, Theme.argb(Theme.accent(), 1));
                if (r[1] != null) Draw.text(ctx, " " + r[1], rx + 4 + Draw.width(r[0]), py + 2, Theme.argb(Theme.MUTED, 1));
                py += 12;
            }
        }

        private static int extra(ModuleList options, Module m) {
            return options.suffix.get() && m.suffix() != null ? Draw.width(" " + m.suffix()) : 0;
        }
    }

    static final class Armor extends HudElement {
        private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

        Armor() { super("Armor", 0.5f, 0.83f); }

        @Override public void render(DrawContext ctx, boolean preview) {
            List<ItemStack> items = new ArrayList<>();
            if (MC.player != null) {
                for (EquipmentSlot s : SLOTS) {
                    ItemStack stack = MC.player.getEquippedStack(s);
                    if (!stack.isEmpty()) items.add(stack);
                }
            }
            if (items.isEmpty()) {
                if (!preview) return;
                items.add(new ItemStack(Items.IRON_HELMET));
                items.add(new ItemStack(Items.IRON_CHESTPLATE));
            }
            width = items.size() * 22 + 4;
            height = 28;
            int px = left(ctx.getScaledWindowWidth()), py = top(ctx.getScaledWindowHeight());
            Draw.rect(ctx, px, py, width, height, 5, back(1));
            for (int i = 0; i < items.size(); i++) {
                ItemStack stack = items.get(i);
                int ix = px + 5 + i * 22;
                ctx.drawItem(stack, ix, py + 2);
                if (stack.isDamageable()) {
                    int percent = 100 * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage();
                    String label = percent + "%";
                    int color = percent > 50 ? 0x4ADE80 : percent > 20 ? 0xFACC15 : 0xF87171;
                    ctx.getMatrices().push();
                    ctx.getMatrices().translate(ix + 8, py + 19, 0);
                    ctx.getMatrices().scale(0.75f, 0.75f, 1);
                    Draw.text(ctx, label, -Draw.width(label) / 2f, 0, Theme.argb(color, 1));
                    ctx.getMatrices().pop();
                }
            }
        }
    }

    static final class Potions extends HudElement {
        Potions() { super("Potions", 1f, 0.62f); }

        @Override public void render(DrawContext ctx, boolean preview) {
            List<String[]> rows = new ArrayList<>();
            if (MC.player != null) {
                for (StatusEffectInstance e : MC.player.getStatusEffects()) {
                    String name = I18n.translate(e.getTranslationKey());
                    if (e.getAmplifier() > 0) name += " " + (e.getAmplifier() + 1);
                    int seconds = e.getDuration() / 20;
                    String time = e.isInfinite() ? "∞" : String.format("%d:%02d", seconds / 60, seconds % 60);
                    rows.add(new String[]{name, time});
                }
            }
            if (rows.isEmpty()) {
                if (!preview) return;
                rows.add(new String[]{"Speed 2", "1:30"});
            }
            int max = 0;
            for (String[] r : rows) max = Math.max(max, Draw.width(r[0]) + Draw.width(r[1]) + 20);
            width = max;
            height = rows.size() * 12 + 6;
            int px = left(ctx.getScaledWindowWidth()), py = top(ctx.getScaledWindowHeight());
            Draw.rect(ctx, px, py, width, height, 5, back(1));
            for (String[] r : rows) {
                Draw.text(ctx, r[0], px + 6, py + 4, Theme.argb(Theme.TEXT, 1));
                Draw.text(ctx, r[1], px + width - 6 - Draw.width(r[1]), py + 4, Theme.argb(Theme.accent(), 1));
                py += 12;
            }
        }
    }

    static final class Toasts extends HudElement {
        Toasts() { super("Notifications", 1f, 0.95f); }

        @Override public void render(DrawContext ctx, boolean preview) {
            List<Notifier.Note> notes = Notifier.active();
            width = 130;
            height = Math.max(1, preview ? 1 : notes.size()) * 26;
            int px = left(ctx.getScaledWindowWidth()), py = top(ctx.getScaledWindowHeight());
            if (preview) {
                card(ctx, px, py, "Notifications", "пример уведомления", 1, 0.6f);
                return;
            }
            long now = System.currentTimeMillis();
            for (Notifier.Note n : notes) {
                float age = now - n.created;
                float fade = Theme.settings().animations.get()
                        ? Math.max(0, Math.min(1, Math.min(age / 180f, (Notifier.durationMs - age) / 250f))) : 1;
                card(ctx, px + (1 - fade) * 30, py, n.title, n.text, fade, 1 - age / Notifier.durationMs);
                py += 26;
            }
        }

        private void card(DrawContext ctx, float px, int py, String title, String text, float fade, float left) {
            Draw.rect(ctx, px, py, width, 23, 5, back(fade));
            Draw.bold(ctx, title, px + 7, py + 3, Theme.argb(Theme.TEXT, fade));
            Draw.text(ctx, Draw.trim(text, width - 14), px + 7, py + 12, Theme.argb(Theme.MUTED, fade));
            Draw.rect(ctx, px + 5, py + 21, (width - 10) * Math.max(0, left), 1, 0, Theme.argb(Theme.accent(), fade));
        }
    }

    static final class Target extends HudElement {
        private float shownHealth = 1;

        Target() { super("TargetHUD", 0.72f, 0.62f); }

        @Override public void render(DrawContext ctx, boolean preview) {
            LivingEntity target = ModuleManager.get(TargetHUD.class).target();
            if (target == null && !preview) return;
            String name = target == null ? "TargetHUD" : target.getName().getString();
            float health = target == null ? 14 : target.getHealth() + target.getAbsorptionAmount();
            float max = target == null ? 20 : target.getMaxHealth();
            float ratio = Math.max(0, Math.min(1, health / max));
            shownHealth = Theme.approach(shownHealth, ratio, 0.016f);
            width = Math.max(120, Draw.boldWidth(name) + 20);
            height = 36;
            int px = left(ctx.getScaledWindowWidth()), py = top(ctx.getScaledWindowHeight());
            Draw.rect(ctx, px, py, width, height, 7, back(1));
            Draw.bold(ctx, name, px + 8, py + 5, Theme.argb(Theme.TEXT, 1));
            String info = String.format(java.util.Locale.ROOT, "%.1f HP", health)
                    + (target == null || MC.player == null ? "" : "  ·  " + Math.round(MC.player.distanceTo(target)) + "m");
            Draw.text(ctx, info, px + 8, py + 17, Theme.argb(Theme.MUTED, 1));
            Draw.rect(ctx, px + 8, py + 29, width - 16, 3, 1.5f, Theme.argb(Theme.TRACK, 1));
            Draw.rect(ctx, px + 8, py + 29, (width - 16) * shownHealth, 3, 1.5f, Theme.argb(Theme.accent(), 1));
        }
    }
}
