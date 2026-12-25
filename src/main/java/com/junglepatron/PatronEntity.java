package com.junglepatron;

import net.minecraft.entity.*;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import java.util.List;

/**
 * Покровитель джунглей. Атаки: укус, ядовитые плевки, удар хвостом, бросок
 * и (ниже половины здоровья) ядовитые лужи. Перед каждой особой атакой есть предупреждение.
 */
public class PatronEntity extends HostileEntity {
    private enum Attack { NONE, SPIT, TAIL, LUNGE, POOLS }

    private final ServerBossBar bar = new ServerBossBar(getDisplayName(), BossBar.Color.GREEN, BossBar.Style.NOTCHED_10);
    private Attack attack = Attack.NONE;
    private int cooldown = 60, timer;

    public PatronEntity(EntityType<? extends PatronEntity> type, World world) {
        super(type, world);
        experiencePoints = 250;
        setPersistent();
    }

    public static DefaultAttributeContainer.Builder attributes() {
        return HostileEntity.createHostileAttributes()
            .add(EntityAttributes.MAX_HEALTH, 300)
            .add(EntityAttributes.ATTACK_DAMAGE, 9)
            .add(EntityAttributes.ARMOR, 6)
            .add(EntityAttributes.MOVEMENT_SPEED, 0.27)
            .add(EntityAttributes.FOLLOW_RANGE, 48)
            .add(EntityAttributes.STEP_HEIGHT, 1.5)
            .add(EntityAttributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.add(5, new WanderAroundFarGoal(this, 0.6));
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 24f));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    public boolean tryAttack(ServerWorld world, Entity target) {
        boolean done = super.tryAttack(world, target);
        if (done && target instanceof LivingEntity living) JungleMod.poison(living, this, 80);
        return done;
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        bar.setPercent(getHealth() / getMaxHealth());
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            attack = Attack.NONE;
            return;
        }
        boolean rage = getHealth() < getMaxHealth() / 2;
        if (attack == Attack.NONE) {
            if (--cooldown > 0) return;
            double distance = distanceTo(target);
            int roll = random.nextInt(rage ? 4 : 3);
            if (roll == 3) attack = Attack.POOLS;
            else if (distance < 6) attack = roll == 0 ? Attack.SPIT : Attack.TAIL;
            else attack = roll == 0 ? Attack.LUNGE : Attack.SPIT;
            timer = 20;
            playSound(attack == Attack.TAIL ? SoundEvents.ENTITY_RAVAGER_ROAR : SoundEvents.ENTITY_SPIDER_AMBIENT, 2f, 0.5f);
            return;
        }
        getLookControl().lookAt(target, 30f, 30f);
        // Предупреждение перед атакой.
        if (timer > 0) {
            world.spawnParticles(attack == Attack.TAIL ? ParticleTypes.CRIT : ParticleTypes.HAPPY_VILLAGER,
                getX(), getY() + (attack == Attack.TAIL ? 0.3 : 3), getZ(), 6,
                attack == Attack.TAIL ? 3 : 0.8, 0.2, attack == Attack.TAIL ? 3 : 0.8, 0);
            timer--;
            return;
        }
        switch (attack) {
            case SPIT -> spit(world, target, rage ? 5 : 3);
            case TAIL -> tail(world);
            case LUNGE -> lunge(target);
            case POOLS -> pools(world);
            default -> {}
        }
        attack = Attack.NONE;
        cooldown = rage ? 45 : 80;
    }

    private void spit(ServerWorld world, LivingEntity target, int count) {
        for (int i = 0; i < count; i++) {
            VenomEntity venom = new VenomEntity(this, world);
            venom.setPosition(getX(), getY() + 2.8, getZ());
            double dx = target.getX() - getX(), dz = target.getZ() - getZ();
            double dy = target.getBodyY(0.5) - venom.getY() + Math.sqrt(dx * dx + dz * dz) * 0.08;
            venom.setVelocity(dx, dy, dz, 1.2f, i == 0 ? 0f : 9f);
            world.spawnEntity(venom);
        }
        playSound(SoundEvents.ENTITY_LLAMA_SPIT, 2f, 0.6f);
    }

    private void tail(ServerWorld world) {
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(5, 1, 5),
                e -> e != this && e.isAlive())) {
            if (!e.damage(world, getDamageSources().mobAttack(this), 8f)) continue;
            e.takeKnockback(1.8, getX() - e.getX(), getZ() - e.getZ());
            e.addVelocity(0, 0.4, 0);
            e.velocityModified = true;
        }
        world.spawnParticles(ParticleTypes.SWEEP_ATTACK, getX(), getY() + 0.5, getZ(), 30, 3.5, 0.2, 3.5, 0);
        playSound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 2f, 0.6f);
    }

    private void lunge(LivingEntity target) {
        Vec3d to = target.getPos().subtract(getPos());
        Vec3d flat = new Vec3d(to.x, 0, to.z).normalize().multiply(Math.min(1.8, 0.4 + to.length() * 0.1));
        setVelocity(flat.x, 0.55, flat.z);
        velocityModified = true;
        playSound(SoundEvents.ENTITY_RAVAGER_ATTACK, 2f, 0.7f);
    }

    private void pools(ServerWorld world) {
        List<ServerPlayerEntity> players = world.getPlayers(p -> !p.isSpectator() && !p.isCreative() && p.squaredDistanceTo(this) < 900);
        for (ServerPlayerEntity p : players) {
            AreaEffectCloudEntity cloud = new AreaEffectCloudEntity(world, p.getX(), p.getY(), p.getZ());
            cloud.setOwner(this);
            cloud.setRadius(2.5f);
            cloud.setDuration(120);
            cloud.setWaitTime(20);
            cloud.addEffect(new StatusEffectInstance(StatusEffects.POISON, 80, 1));
            cloud.addEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1));
            world.spawnEntity(cloud);
        }
        playSound(SoundEvents.ENTITY_WITCH_THROW, 2f, 0.5f);
    }

    @Override
    public boolean canHaveStatusEffect(StatusEffectInstance effect) {
        return effect.getEffectType() != StatusEffects.POISON && super.canHaveStatusEffect(effect);
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (source.isOf(DamageTypes.IN_WALL)) return false;
        return super.damage(world, source, amount);
    }

    @Override
    public boolean handleFallDamage(float distance, float multiplier, DamageSource source) { return false; }

    @Override
    public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        bar.addPlayer(player);
    }

    @Override
    public void onStoppedTrackingBy(ServerPlayerEntity player) {
        super.onStoppedTrackingBy(player);
        bar.removePlayer(player);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        bar.setName(getDisplayName());
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_SPIDER_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_SPIDER_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_RAVAGER_DEATH; }

    @Override
    public float getSoundPitch() { return 0.6f; }
}
