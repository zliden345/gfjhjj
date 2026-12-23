package com.cloudmon.client;

import com.cloudmon.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.SpawnReason;
import net.minecraft.world.World;
import java.util.*;

/** 3D-модели клаудмонов для интерфейсов. */
final class Previews {
    private static final Map<Species, CloudmonEntity> MODELS = new EnumMap<>(Species.class);
    private static World world;

    static void draw(DrawContext ctx, Species s, int stones, int x, int y, int w, int h, int size, float mx, float my) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) return;
        if (world != client.world) { MODELS.clear(); world = client.world; }
        CloudmonEntity e = MODELS.computeIfAbsent(s,
            k -> CloudmonMod.TYPES.get(k).create(client.world, SpawnReason.LOAD));
        if (e == null) return;
        // Одна модель на вид: камни выставляем перед каждой отрисовкой.
        e.setStones(stones);
        InventoryScreen.drawEntity(ctx, x, y, x + w, y + h, size, 0.0625f, mx, my, e);
    }
}
