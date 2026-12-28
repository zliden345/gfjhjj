package com.yosip.client.module.world;

import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.combat.KillAura;
import com.yosip.client.module.player.AutoEat;
import com.yosip.client.util.Rotations;
import net.minecraft.block.BlockState;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class Nuker extends Module {
    private final Setting.Num radius = num("Radius", 4.0, 1.0, 5.0, 0.5);
    private final Setting.Mode shape = mode("Shape", "Flat", "Flat", "All", "Same block");
    private final Setting.Bool silentRotation = bool("Silent rotation", true);
    private BlockPos current;

    public Nuker() { super("Nuker", Category.WORLD, "Ломает блоки вокруг игрока"); }

    @Override public String suffix() { return shape.get(); }

    @Override protected void onDisable() {
        if (current != null && mc.interactionManager != null) mc.interactionManager.cancelBlockBreaking();
        current = null;
    }

    @Override public void onTick() {
        if (mc.currentScreen != null || mc.player.isSpectator() || ModuleManager.get(AutoEat.class).isEating()
                || ModuleManager.get(KillAura.class).target() != null) return;
        if (current == null || !valid(current)) current = find();
        if (current == null) return;
        Vec3d center = Vec3d.ofCenter(current);
        float[] rot = Rotations.lookAt(center);
        if (!Rotations.request(rot[0], rot[1], Rotations.NUKER, silentRotation.get())) return;
        Vec3d d = mc.player.getEyePos().subtract(center);
        Direction face = Direction.getFacing(d.x, d.y, d.z);
        if (mc.interactionManager.updateBlockBreakingProgress(current, face)) mc.player.swingHand(Hand.MAIN_HAND);
    }

    private boolean valid(BlockPos pos) {
        BlockState state = mc.world.getBlockState(pos);
        if (state.isAir() || !state.getFluidState().isEmpty() || state.getHardness(mc.world, pos) < 0) return false;
        if (mc.player.getEyePos().distanceTo(Vec3d.ofCenter(pos)) > Math.min(radius.get(), mc.player.getBlockInteractionRange())) return false;
        // Flat keeps the floor the player stands on.
        if (shape.is("Flat") && pos.getY() < mc.player.getBlockPos().getY()) return false;
        if (shape.is("Same block")) {
            var held = mc.player.getMainHandStack().getItem();
            return state.getBlock().asItem() == held;
        }
        return true;
    }

    private BlockPos find() {
        int r = (int) Math.ceil(radius.get());
        BlockPos origin = BlockPos.ofFloored(mc.player.getEyePos());
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(origin.add(-r, -r, -r), origin.add(r, r, r))) {
            double dist = mc.player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(pos));
            if (dist < bestDistance && valid(pos)) {
                bestDistance = dist;
                best = pos.toImmutable();
            }
        }
        return best;
    }
}
