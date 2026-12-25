package com.junglepatron;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;

/** Ядовитый плевок босса. */
public class VenomEntity extends ThrownItemEntity {
    public VenomEntity(EntityType<? extends VenomEntity> type, World world) { super(type, world); }

    public VenomEntity(LivingEntity owner, World world) {
        super(JungleMod.VENOM, owner, world, new ItemStack(Items.SLIME_BALL));
    }

    @Override
    protected Item getDefaultItem() { return Items.SLIME_BALL; }

    @Override
    public void tick() {
        super.tick();
        if (getWorld() instanceof ServerWorld world) {
            world.spawnParticles(ParticleTypes.ITEM_SLIME, getX(), getY(), getZ(), 3, 0.1, 0.1, 0.1, 0);
            if (age > 100) discard();
        }
    }

    @Override
    protected void onCollision(HitResult hit) {
        super.onCollision(hit);
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (hit instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity target
                && getOwner() instanceof LivingEntity boss && target != boss
                && target.damage(world, world.getDamageSources().thrown(this, boss), 6f))
            JungleMod.poison(target, boss, 100);
        discard();
    }
}
