package com.junglepatron.sun;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/** Золотой посох: мощный солнечный луч с перезарядкой 5 секунд. */
public class SunStaffItem extends Item {
    public SunStaffItem(Settings settings) { super(settings); }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user.getItemCooldownManager().isCoolingDown(stack)) return ActionResult.FAIL;
        if (world instanceof ServerWorld server) {
            Vec3d from = user.getEyePos();
            Vec3d to = from.add(user.getRotationVector().multiply(28));
            HitResult wall = world.raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, user));
            if (wall.getType() != HitResult.Type.MISS) to = wall.getPos();
            Vec3d end = to;
            for (LivingEntity e : server.getEntitiesByClass(LivingEntity.class, new Box(from, end).expand(1),
                    e -> e != user && e.isAlive() && e.getBoundingBox().expand(0.4).raycast(from, end).isPresent())) {
                if (e.damage(server, world.getDamageSources().indirectMagic(user, user), 14f)) e.setOnFireFor(4f);
            }
            Vec3d step = end.subtract(from);
            for (double d = 1; d < step.length(); d += 0.4) {
                Vec3d p = from.add(step.normalize().multiply(d));
                server.spawnParticles(ParticleTypes.END_ROD, p.x, p.y - 0.15, p.z, 1, 0, 0, 0, 0);
                server.spawnParticles(ParticleTypes.WAX_ON, p.x, p.y - 0.15, p.z, 2, 0.1, 0.1, 0.1, 0);
            }
            world.playSound(null, from.x, from.y, from.z, SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 1f, 2f);
            stack.damage(1, user, LivingEntity.getSlotForHand(hand));
        }
        user.getItemCooldownManager().set(stack, 100);
        return ActionResult.SUCCESS;
    }
}
