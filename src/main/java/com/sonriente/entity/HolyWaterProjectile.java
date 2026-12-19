package com.sonriente.entity;

import com.sonriente.registry.ModEntities;
import com.sonriente.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;

public class HolyWaterProjectile extends ThrowableItemProjectile {

    public HolyWaterProjectile(EntityType<? extends HolyWaterProjectile> type, Level level) {
        super(type, level);
    }

    public HolyWaterProjectile(Level level, LivingEntity owner) {
        super(ModEntities.HOLY_WATER.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.HOLY_WATER.get();
    }

    @Override
    protected float getGravity() {
        return 0.05F;
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (this.level() instanceof ServerLevel sl) {
            AABB box = this.getBoundingBox().inflate(4.0D, 2.5D, 4.0D);
            for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, box)) {
                if (le instanceof SonrienteEntity s) {
                    s.holyHit(35.0F, 160);
                } else if (le.getMobType() == MobType.UNDEAD) {
                    le.hurt(this.damageSources().magic(), 8.0F);
                    le.setSecondsOnFire(4);
                }
            }
            sl.sendParticles(ParticleTypes.SPLASH, getX(), getY(), getZ(), 50, 0.6D, 0.4D, 0.6D, 0.2D);
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.3D, getZ(), 25, 0.5D, 0.5D, 0.5D, 0.08D);
            sl.playSound(null, this.blockPosition(), SoundEvents.SPLASH_POTION_BREAK, SoundSource.NEUTRAL, 1.0F, 1.0F);
            sl.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 2.0F, 0.6F);
            this.discard();
        }
    }
}
