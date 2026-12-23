package com.cloudmon;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.util.math.Vec3d;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

public class CloudmonEntity extends PathAwareEntity {
    /** Временный боец игрока: не сохраняется в мире. */
    public boolean partner;
    public boolean inBattle;
    /** Клаудмон тренера или лидера: исчезает после боя и не сохраняется. */
    public boolean temporary;
    /** Надетые камни, синхронизируются с клиентом. */
    private static final TrackedData<Integer> STONES =
        DataTracker.registerData(CloudmonEntity.class, TrackedDataHandlerRegistry.INTEGER);

    public CloudmonEntity(EntityType<? extends CloudmonEntity> type, World world) {
        super(type, world);
        setInvulnerable(true);
    }

    public Species species() {
        return Species.byId(EntityType.getId(getType()).getPath());
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(STONES, 0);
    }

    public int getStones() { return dataTracker.get(STONES); }
    public void setStones(int stones) { dataTracker.set(STONES, stones); }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(1, new WanderAroundFarGoal(this, 0.8) {
            @Override public boolean canStart() { return !partner && super.canStart(); }
        });
        goalSelector.add(2, new LookAtEntityGoal(this, PlayerEntity.class, 8f));
        goalSelector.add(3, new LookAroundGoal(this));
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (player.getStackInHand(hand).isOf(CloudmonMod.CLOUDBALL)) return ActionResult.PASS;
        if (hand == Hand.MAIN_HAND && player instanceof ServerPlayerEntity p) {
            if (partner) {
                if (Companions.owns(p, this)) {
                    if (player.getStackInHand(hand).getItem() instanceof StoneItem stone) Menus.wearInHand(p, stone.element);
                    else if (p.isSneaking() && species().rideable()) Companions.ride(p);
                    else Menus.stats(p);
                }
            }
            else if (!inBattle) Chat.say(p, "Наведите прицел на него и нажмите R, чтобы начать бой.", net.minecraft.util.Formatting.GRAY);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof PlayerEntity player && species().rideable()
            ? player : super.getControllingPassenger();
    }

    @Override
    protected void tickControlled(PlayerEntity rider, Vec3d input) {
        super.tickControlled(rider, input);
        setRotation(rider.getYaw(), rider.getPitch() * 0.5f);
        prevYaw = bodyYaw = headYaw = getYaw();
        // Акварио держится у поверхности и быстро плывёт.
        if (species() == Species.AKVARIO && isTouchingWater()) {
            Vec3d velocity = getVelocity();
            double push = rider.forwardSpeed > 0 ? 0.09 : 0;
            double yaw = Math.toRadians(getYaw());
            double rise = isSubmergedInWater() ? 0.12 : Math.max(velocity.y, 0);
            setVelocity(velocity.x - Math.sin(yaw) * push, rise, velocity.z + Math.cos(yaw) * push);
        }
    }

    @Override
    protected Vec3d getControlledMovementInput(PlayerEntity rider, Vec3d input) {
        float forward = rider.forwardSpeed > 0 ? rider.forwardSpeed : rider.forwardSpeed * 0.3f;
        return new Vec3d(rider.sidewaysSpeed * 0.5f, 0, forward);
    }

    @Override
    protected float getSaddledSpeed(PlayerEntity rider) {
        float boost = species() == Species.LIGHTBLITZ ? 2.0f : species() == Species.AKVARIO ? 0.6f : 1.3f;
        return (float) getAttributeValue(EntityAttributes.MOVEMENT_SPEED) * boost;
    }

    @Override
    public boolean shouldSave() {
        return !partner && !temporary && super.shouldSave();
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        setAiDisabled(false);
    }
}
