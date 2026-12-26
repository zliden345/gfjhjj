package com.junglepatron.sun;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

/** Солнечный рыцарь: крепкий воин с Мечом солнца. */
public class SunKnightEntity extends HostileEntity {
    public SunKnightEntity(EntityType<? extends SunKnightEntity> type, World world) {
        super(type, world);
        experiencePoints = 15;
        equipStack(EquipmentSlot.MAINHAND, new ItemStack(Sun.SWORD));
        // Меч выпадает из таблицы добычи, а не из руки.
        setEquipmentDropChance(EquipmentSlot.MAINHAND, 0f);
    }

    public static DefaultAttributeContainer.Builder attributes() {
        return HostileEntity.createHostileAttributes().add(EntityAttributes.MAX_HEALTH, 40)
            .add(EntityAttributes.ATTACK_DAMAGE, 3).add(EntityAttributes.ARMOR, 10)
            .add(EntityAttributes.MOVEMENT_SPEED, 0.25).add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.5);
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
    protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_BLAZE_AMBIENT; }
    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_IRON_GOLEM_HURT; }
    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_BLAZE_DEATH; }
}
