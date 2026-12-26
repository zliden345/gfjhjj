package com.junglepatron.sun;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

/** Солнечный упырь: быстрый и бегает вприпрыжку. */
public class SunGhoulEntity extends HostileEntity {
    public SunGhoulEntity(EntityType<? extends SunGhoulEntity> type, World world) { super(type, world); }

    public static DefaultAttributeContainer.Builder attributes() {
        return HostileEntity.createHostileAttributes().add(EntityAttributes.MAX_HEALTH, 18)
            .add(EntityAttributes.ATTACK_DAMAGE, 4).add(EntityAttributes.MOVEMENT_SPEED, 0.34)
            .add(EntityAttributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.add(5, new WanderAroundFarGoal(this, 0.8));
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 16f));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        if (isOnGround() && !getNavigation().isIdle() && age % 14 == 0) getJumpControl().setActive();
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_HUSK_AMBIENT; }
    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_HUSK_HURT; }
    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_HUSK_DEATH; }
    @Override
    public float getSoundPitch() { return 1.5f; }
}
