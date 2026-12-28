package com.yosip.client.render;

import com.yosip.client.core.FriendManager;
import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.render.ItemESP;
import com.yosip.client.module.render.NameTags;
import com.yosip.client.ui.Draw;
import com.yosip.client.ui.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

/** Projects world positions to the screen and draws name tags and item names. */
public final class NameTagRenderer {
    private static final EquipmentSlot[] GEAR = {EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND};

    private NameTagRenderer() {}

    private static float[] project(Vec3d world, int width, int height) {
        Vec3d rel = world.subtract(WorldOverlay.camera);
        Vector4f v = new Vector4f((float) rel.x, (float) rel.y, (float) rel.z, 1f);
        v.mul(WorldOverlay.VIEW).mul(WorldOverlay.PROJECTION);
        if (v.w <= 0.05f) return null;
        return new float[]{(v.x / v.w + 1) / 2 * width, (1 - v.y / v.w) / 2 * height};
    }

    public static void render(DrawContext ctx, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        NameTags tags = ModuleManager.get(NameTags.class);
        ItemESP items = ModuleManager.get(ItemESP.class);
        boolean itemNames = items.isEnabled() && items.names.get();
        if (mc.world == null || (!tags.isEnabled() && !itemNames)) return;
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();

        for (Entity e : mc.world.getEntities()) {
            if (e == mc.player) continue;
            if (itemNames && e instanceof ItemEntity item) {
                float[] p = project(e.getLerpedPos(delta).add(0, 0.6, 0), sw, sh);
                if (p == null) continue;
                String label = item.getStack().getName().getString()
                        + (item.getStack().getCount() > 1 ? " x" + item.getStack().getCount() : "");
                int w = Draw.width(label);
                Draw.rect(ctx, p[0] - w / 2f - 3, p[1] - 6, w + 6, 12, 3, Theme.argb(Theme.BACKGROUND, 0.7f));
                Draw.text(ctx, label, p[0] - w / 2f, p[1] - 4, Theme.argb(items.itemColor.get(), 1));
            } else if (tags.isEnabled() && e instanceof LivingEntity living && !(e instanceof ArmorStandEntity)
                    && (e instanceof PlayerEntity || tags.mobs.get()) && living.isAlive()) {
                float[] p = project(e.getLerpedPos(delta).add(0, e.getHeight() + 0.45, 0), sw, sh);
                if (p != null) tag(ctx, tags, living, p[0], p[1]);
            }
        }
    }

    private static void tag(DrawContext ctx, NameTags tags, LivingEntity e, float x, float y) {
        String name = e.getName().getString();
        String hp = tags.health.get() ? "  " + Math.round(e.getHealth() + e.getAbsorptionAmount()) + " HP" : "";
        String dist = tags.distance.get() ? "  " + Math.round(MinecraftClient.getInstance().player.distanceTo(e)) + "m" : "";
        float ratio = Math.max(0, Math.min(1, e.getHealth() / e.getMaxHealth()));
        int nameColor = FriendManager.isFriend(e) ? 0x4ADE80 : Theme.TEXT;
        int hpColor = Theme.mix(0xF87171, 0x4ADE80, ratio);
        int w = Draw.boldWidth(name) + Draw.width(hp) + Draw.width(dist) + 10;

        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0);
        ctx.getMatrices().scale(tags.scale.f(), tags.scale.f(), 1);
        float left = -w / 2f;
        Draw.rect(ctx, left, -14, w, 14, 3, Theme.argb(Theme.BACKGROUND, 0.75f));
        Draw.bold(ctx, name, left + 5, -11, Theme.argb(nameColor, 1));
        Draw.text(ctx, hp, left + 5 + Draw.boldWidth(name), -11, Theme.argb(hpColor, 1));
        Draw.text(ctx, dist, left + 5 + Draw.boldWidth(name) + Draw.width(hp), -11, Theme.argb(Theme.MUTED, 1));
        Draw.rect(ctx, left + 2, -1.5f, (w - 4) * ratio, 1, 0, Theme.argb(hpColor, 1));
        if (tags.armor.get()) {
            List<ItemStack> gear = new ArrayList<>();
            for (EquipmentSlot slot : GEAR) {
                ItemStack stack = e.getEquippedStack(slot);
                if (!stack.isEmpty()) gear.add(stack);
            }
            int ix = -gear.size() * 8;
            for (ItemStack stack : gear) {
                ctx.drawItem(stack, ix, -31);
                ix += 16;
            }
        }
        ctx.getMatrices().pop();
    }
}
