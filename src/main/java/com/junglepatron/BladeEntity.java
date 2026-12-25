package com.junglepatron;

import net.minecraft.entity.*;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import java.util.*;

/** Летящий ядовитый клинок. Сам предмет остаётся у игрока, поэтому потерять его нельзя. */
public class BladeEntity extends Entity implements FlyingItemEntity {
    private static final Map<UUID, BladeEntity> FLYING = new HashMap<>();
    private PlayerEntity owner;
    private boolean returning;
    private final Set<Entity> hit = new HashSet<>();

    public BladeEntity(EntityType<? extends BladeEntity> type, World world) {
        super(type, world);
        noClip = true;
    }

    public static void tryThrow(ServerPlayerEntity player) {
        ItemStack stack = player.getMainHandStack();
        if (!stack.isOf(JungleMod.BLADE) || player.isSpectator() || !player.isAlive()) return;
        BladeEntity old = FLYING.get(player.getUuid());
        if (old != null && !old.isRemoved()) return;
        ServerWorld world = player.getServerWorld();
        BladeEntity blade = new BladeEntity(JungleMod.BLADE_ENTITY, world);
        blade.owner = player;
        blade.setPosition(player.getX(), player.getEyeY() - 0.2, player.getZ());
        blade.setVelocity(player.getRotationVector().multiply(1.4));
        world.spawnEntity(blade);
        FLYING.put(player.getUuid(), blade);
        stack.damage(1, player, EquipmentSlot.MAINHAND);
        player.swingHand(net.minecraft.util.Hand.MAIN_HAND, true);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_TRIDENT_THROW.value(),
            SoundCategory.PLAYERS, 1f, 1.2f);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (owner == null || !owner.isAlive() || owner.getWorld() != world || age > 100) {
            discard();
            return;
        }
        if (!returning && age > 15) returning = true;
        Vec3d pos = getPos();
        if (returning) {
            Vec3d home = owner.getEyePos().subtract(0, 0.4, 0).subtract(pos);
            if (home.length() < 1.6) {
                world.playSound(null, getX(), getY(), getZ(), SoundEvents.ENTITY_ITEM_PICKUP,
                    SoundCategory.PLAYERS, 0.6f, 1.4f);
                discard();
                return;
            }
            setVelocity(home.normalize().multiply(1.5));
        }
        Vec3d next = pos.add(getVelocity());
        if (!returning) {
            HitResult wall = world.raycast(new RaycastContext(pos, next, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, this));
            if (wall.getType() != HitResult.Type.MISS) {
                next = wall.getPos();
                returning = true;
            }
        }
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class,
                getBoundingBox().stretch(next.subtract(pos)).expand(0.4),
                e -> e != owner && e.isAlive() && !e.isSpectator())) {
            if (!hit.add(target)) continue;
            if (target.damage(world, world.getDamageSources().thrown(this, owner), 8f))
                JungleMod.poison(target, owner, 160);
            returning = true;
        }
        setPosition(next.x, next.y, next.z);
        world.spawnParticles(ParticleTypes.ITEM_SLIME, getX(), getY(), getZ(), 1, 0.05, 0.05, 0.05, 0);
    }

    @Override
    public ItemStack getStack() { return new ItemStack(JungleMod.BLADE); }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {}

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {}

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {}

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) { return false; }
}
