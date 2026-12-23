package com.cloudmon;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** Бродячий тренер: правый клик начинает бой. */
public class TrainerEntity extends PathAwareEntity {
    /** Время мира, до которого тренер отдыхает после поражения. */
    public long restUntil;

    public TrainerEntity(EntityType<? extends TrainerEntity> type, World world) {
        super(type, world);
        setInvulnerable(true);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(1, new WanderAroundFarGoal(this, 0.6));
        goalSelector.add(2, new LookAtEntityGoal(this, PlayerEntity.class, 8f));
        goalSelector.add(3, new LookAroundGoal(this));
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand == Hand.MAIN_HAND && player instanceof ServerPlayerEntity p) {
            if (getWorld().getTime() < restUntil) Chat.say(p, "Тренер: «Мои клаудмоны отдыхают, приходи завтра».", Formatting.GRAY);
            else Battles.startTrainer(p, this);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) { return false; }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putLong("restUntil", restUntil);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        restUntil = nbt.getLong("restUntil");
        setAiDisabled(false);
    }
}
