package com.yosip.client.module.world;

import com.yosip.client.core.ModuleManager;
import com.yosip.client.module.player.AutoEat;
import com.yosip.client.util.Inventory;
import com.yosip.client.util.Rotations;
import net.minecraft.block.FallingBlock;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class Scaffold extends Module {
    private final Setting.Bool tower = bool("Tower", true);
    private final Setting.Bool silentRotation = bool("Silent rotation", true);
    private final Setting.Num predict = num("Look ahead", 1, 0, 4, 1);

    public Scaffold() { super("Scaffold", Category.WORLD, "Ставит блоки под ногами"); }

    @Override public void onTick() {
        if (mc.currentScreen != null || mc.player.isSpectator() || ModuleManager.get(AutoEat.class).isEating()) return;
        int slot = isBlock(mc.player.getMainHandStack())
                ? mc.player.getInventory().selectedSlot : Inventory.findHotbar(this::isBlock);
        if (slot < 0) return;
        Vec3d v = mc.player.getVelocity();
        BlockPos below = BlockPos.ofFloored(mc.player.getX() + v.x * predict.i(),
                mc.player.getY() - 0.5, mc.player.getZ() + v.z * predict.i());
        if (!mc.world.getBlockState(below).isReplaceable()) return;
        BlockHitResult hit = support(below);
        if (hit == null) {
            // Diagonal gap: fill the neighbour that has something to build on first.
            for (Direction d : Direction.Type.HORIZONTAL) {
                BlockPos side = below.offset(d);
                if (mc.world.getBlockState(side).isReplaceable() && (hit = support(side)) != null) break;
            }
        }
        if (hit == null) return;
        float[] rot = Rotations.lookAt(hit.getPos());
        if (!Rotations.request(rot[0], rot[1], Rotations.SCAFFOLD, silentRotation.get())) return;
        int previous = mc.player.getInventory().selectedSlot;
        mc.player.getInventory().setSelectedSlot(slot);
        ActionResult result = mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
        if (result.isAccepted()) mc.player.swingHand(Hand.MAIN_HAND);
        mc.player.getInventory().setSelectedSlot(previous);
        if (tower.get() && mc.options.jumpKey.isPressed() && !com.yosip.client.util.Movement.hasInput()) {
            mc.player.setVelocity(0, 0.42, 0);
        }
    }

    private BlockHitResult support(BlockPos target) {
        for (Direction d : new Direction[]{Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            BlockPos neighbour = target.offset(d);
            if (mc.world.getBlockState(neighbour).isReplaceable()) continue;
            Direction face = d.getOpposite();
            Vec3d point = Vec3d.ofCenter(neighbour).add(Vec3d.of(face.getVector()).multiply(0.5));
            return new BlockHitResult(point, face, neighbour, false);
        }
        return null;
    }

    private boolean isBlock(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item && !(item.getBlock() instanceof FallingBlock)
                && item.getBlock().getDefaultState().isSolidBlock(mc.world, BlockPos.ORIGIN);
    }
}
