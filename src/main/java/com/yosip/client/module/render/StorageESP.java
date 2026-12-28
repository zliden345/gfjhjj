package com.yosip.client.module.render;

import net.minecraft.block.entity.*;
import net.minecraft.util.math.BlockPos;
import java.util.ArrayList;
import java.util.List;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class StorageESP extends Module {
    public record Found(BlockPos pos, int color) {}

    private final Setting.Num range = num("Chunk radius", 6, 1, 12, 1);
    private final Setting.Bool chests = bool("Chests and barrels", true);
    private final Setting.Bool enderChests = bool("Ender chests", true);
    private final Setting.Bool shulkers = bool("Shulker boxes", true);
    private final Setting.Bool machines = bool("Furnaces and hoppers", false);
    private final List<Found> found = new ArrayList<>();
    private int timer;

    public StorageESP() { super("StorageESP", Category.RENDER, "Показывает хранилища сквозь стены"); }

    public List<Found> found() { return found; }

    @Override protected void onEnable() { timer = 0; }
    @Override protected void onDisable() { found.clear(); }

    @Override public void onTick() {
        if (timer-- > 0) return;
        timer = 20;
        found.clear();
        int cx = mc.player.getChunkPos().x, cz = mc.player.getChunkPos().z, r = range.i();
        for (int x = cx - r; x <= cx + r; x++) {
            for (int z = cz - r; z <= cz + r; z++) {
                if (!mc.world.getChunkManager().isChunkLoaded(x, z)) continue;
                for (BlockEntity be : mc.world.getChunk(x, z).getBlockEntities().values()) {
                    int color = colorOf(be);
                    if (color >= 0) found.add(new Found(be.getPos().toImmutable(), color));
                }
            }
        }
    }

    private int colorOf(BlockEntity be) {
        if ((be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity) && chests.get()) return 0xF59E0B;
        if (be instanceof EnderChestBlockEntity && enderChests.get()) return 0xA855F7;
        if (be instanceof ShulkerBoxBlockEntity && shulkers.get()) return 0xEC4899;
        if ((be instanceof AbstractFurnaceBlockEntity || be instanceof HopperBlockEntity
                || be instanceof DispenserBlockEntity) && machines.get()) return 0x9CA3AF;
        return -1;
    }
}
