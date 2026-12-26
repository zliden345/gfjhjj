package com.junglepatron.sun;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Солнечный прыгун: заяц, который прыгает прямо в игрока. */
public class SunHopperEntity extends HostileEntity {
    private int wait = 20, bite;

    public SunHopperEntity(EntityType<? extends SunHopperEntity> type, World world) { super(type, world); }

    public static DefaultAttributeContainer.Builder attributes() {
        return HostileEntity.createHostileAttributes().add(EntityAttributes.MAX_HEALTH, 16)
            .add(EntityAttributes.ATTACK_DAMAGE, 5).add(EntityAttributes.MOVEMENT_SPEED, 0.3)
            .add(EntityAttributes.SAFE_FALL_DISTANCE, 12);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(5, new WanderAroundFarGoal(this, 0.8));
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 16f));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        LivingEntity target = getTarget();
        if (bite > 0) bite--;
        if (target == null || !target.isAlive()) return;
        getLookControl().lookAt(target, 30f, 30f);
        if (bite == 0 && getBoundingBox().expand(0.3).intersects(target.getBoundingBox())) {
            tryAttack(world, target);
            bite = 20;
        }
        if (isOnGround() && --wait <= 0) {
            Vec3d to = target.getPos().subtract(getPos());
            double length = Math.sqrt(to.x * to.x + to.z * to.z);
            if (length > 0.1) {
                double speed = Math.min(0.9, 0.25 + length * 0.07);
                setYaw((float) (Math.atan2(to.z, to.x) * 180 / Math.PI) - 90);
                setBodyYaw(getYaw());
                setVelocity(to.x / length * speed, 0.55, to.z / length * speed);
                velocityModified = true;
                playSound(SoundEvents.ENTITY_RABBIT_JUMP, 1f, 0.8f);
            }
            wait = 12;
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_RABBIT_HURT; }
    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_RABBIT_DEATH; }
}
