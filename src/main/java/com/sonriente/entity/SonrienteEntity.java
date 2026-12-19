package com.sonriente.entity;

import com.sonriente.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * El Sonriente: se congela cuando lo mirás, se mueve cuando no lo mirás.
 * Aparece solo de noche / en la oscuridad, te persigue, se teletransporta a tu espalda.
 */
public class SonrienteEntity extends Monster {

    /** true = el jugador lo está mirando y esta congelado */
    private static final EntityDataAccessor<Boolean> WATCHED =
            SynchedEntityData.defineId(SonrienteEntity.class, EntityDataSerializers.BOOLEAN);

    private static final String K_MUSIC_UNTIL = "sonriente_music_until";
    private static final String K_MUSIC_KIND = "sonriente_music_kind";
    private static final String K_BEAT = "sonriente_beat";
    private static final String K_SCARE = "sonriente_scare";

    private static final int AMBIENT_TICKS = 800;  // 40 s
    private static final int CHASE_TICKS = 432;    // 21.6 s

    private int teleportCooldown = 300;

    public SonrienteEntity(EntityType<? extends SonrienteEntity> type, Level level) {
        super(type, level);
        this.xpReward = 30;
        if (this.getNavigation() instanceof GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 80.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.ATTACK_DAMAGE, 7.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8D)
                .add(Attributes.ARMOR, 4.0D);
    }

    public static boolean checkSonrienteSpawn(EntityType<SonrienteEntity> type, ServerLevelAccessor level,
                                              MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (!Monster.checkMonsterSpawnRules(type, level, reason, pos, random)) return false;
        if (reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND) return true;
        if (random.nextInt(3) != 0) return false; // aun mas raro
        return level.getEntitiesOfClass(SonrienteEntity.class, new AABB(pos).inflate(96.0D)).isEmpty();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, false));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25D, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 32.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, null));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(WATCHED, false);
    }

    public boolean isWatched() {
        return this.entityData.get(WATCHED);
    }

    /** Congelado mientras lo miran (no ejecuta IA, no se mueve). */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || this.entityData.get(WATCHED);
    }

    // ------------------------------------------------------------------ logica

    @Override
    public void tick() {
        if (!this.level().isClientSide && this.tickCount % 2 == 0) {
            updateSight();
        }
        super.tick();
        if (!this.level().isClientSide && this.tickCount % 5 == 0) {
            horrorTick();
        }
    }

    private boolean isLookedAtBy(Player p, double dist) {
        Vec3 look = p.getViewVector(1.0F).normalize();
        Vec3 to = this.getEyePosition().subtract(p.getEyePosition());
        if (to.lengthSqr() < 1.0E-4) return true;
        double dot = look.dot(to.normalize());
        return dot > 0.55D && p.hasLineOfSight(this);
    }

    private void updateSight() {
        boolean frozen = false;
        for (Player p : this.level().players()) {
            if (p.isSpectator()) continue;
            double d = this.distanceTo(p);
            if (d > 64.0D) continue;
            if (isLookedAtBy(p, d)) {
                if (d > 2.5D) frozen = true;
                if (p instanceof ServerPlayer sp) onSeenBy(sp, d);
            }
        }
        if (frozen != this.entityData.get(WATCHED)) {
            this.entityData.set(WATCHED, frozen);
            if (frozen) this.getNavigation().stop();
        }
    }

    private void onSeenBy(ServerPlayer sp, double d) {
        long now = this.level().getGameTime();
        CompoundTag data = sp.getPersistentData();
        if (d < 32.0D && now >= data.getLong(K_SCARE)) {
            data.putLong(K_SCARE, now + 600L);
            sp.playNotifySound(ModSounds.JUMPSCARE.get(), SoundSource.HOSTILE, 1.0F, 0.95F + this.random.nextFloat() * 0.1F);
            sp.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0, false, false));
            if (d < 12.0D) sp.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, false));
            if (this.getTarget() == null && !sp.isCreative()) this.setTarget(sp);
        }
    }

    private void horrorTick() {
        ServerLevel sl = (ServerLevel) this.level();
        long now = sl.getGameTime();
        Player teleportVictim = null;
        boolean anyoneWatching = this.entityData.get(WATCHED);

        for (ServerPlayer sp : sl.players()) {
            if (sp.isSpectator()) continue;
            double d = this.distanceTo(sp);
            if (d > 48.0D) continue;
            CompoundTag data = sp.getPersistentData();

            // musica dinamica: ambiente lejos, persecucion cuando te caza
            boolean chase = this.getTarget() == sp && d < 24.0D;
            long until = data.getLong(K_MUSIC_UNTIL);
            int kind = data.getInt(K_MUSIC_KIND);
            if (chase && (kind != 2 || now >= until)) {
                if (kind == 1 && now < until) {
                    sp.connection.send(new ClientboundStopSoundPacket(ModSounds.MUSIC_AMBIENT.getId(), null));
                }
                sp.playNotifySound(ModSounds.MUSIC_CHASE.get(), SoundSource.HOSTILE, 0.9F, 1.0F);
                data.putInt(K_MUSIC_KIND, 2);
                data.putLong(K_MUSIC_UNTIL, now + CHASE_TICKS);
            } else if (!chase && now >= until && d < 40.0D) {
                sp.playNotifySound(ModSounds.MUSIC_AMBIENT.get(), SoundSource.AMBIENT, 0.8F, 1.0F);
                data.putInt(K_MUSIC_KIND, 1);
                data.putLong(K_MUSIC_UNTIL, now + AMBIENT_TICKS);
            }

            // latido: mas rapido cuanto mas cerca
            if (d < 14.0D && now >= data.getLong(K_BEAT)) {
                sp.playNotifySound(ModSounds.HEARTBEAT.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
                data.putLong(K_BEAT, now + (long) (14 + d * 3.0D));
            }

            if (this.getTarget() == sp) teleportVictim = sp;
        }

        // grito al empezar a perseguir de cerca
        if (this.isAggressive() && this.tickCount % 200 == 0 && this.random.nextInt(2) == 0) {
            this.playSound(ModSounds.SCREAM.get(), 2.6F, 0.9F + this.random.nextFloat() * 0.2F);
        }

        // se teletransporta a tu espalda si esta lejos y nadie lo mira
        if (this.teleportCooldown > 0) this.teleportCooldown -= 5;
        if (teleportVictim != null && !anyoneWatching && this.teleportCooldown <= 0
                && this.distanceTo(teleportVictim) > 22.0D && this.random.nextInt(8) == 0) {
            teleportBehind(teleportVictim);
        }
    }

    private void teleportBehind(Player p) {
        Vec3 back = p.getLookAngle().multiply(1, 0, 1);
        if (back.lengthSqr() < 1.0E-4) return;
        back = back.normalize().scale(-(10 + this.random.nextInt(5)));
        double tx = p.getX() + back.x + (this.random.nextDouble() - 0.5D) * 4.0D;
        double tz = p.getZ() + back.z + (this.random.nextDouble() - 0.5D) * 4.0D;
        BlockPos pos = findStandable(BlockPos.containing(tx, p.getY(), tz));
        if (pos == null) return;
        this.getNavigation().stop();
        this.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, this.random.nextFloat() * 360F, 0F);
        this.teleportCooldown = 400;
        this.level().playSound(null, pos, ModSounds.WHISPER.get(), SoundSource.HOSTILE, 2.0F, 0.8F);
    }

    private BlockPos findStandable(BlockPos start) {
        for (int dy = 5; dy >= -8; dy--) {
            BlockPos c = start.offset(0, dy, 0);
            BlockPos below = c.below();
            BlockState bs = this.level().getBlockState(below);
            if (bs.isFaceSturdy(this.level(), below, Direction.UP)
                    && this.level().noCollision(this.getType().getAABB(c.getX() + 0.5D, c.getY(), c.getZ() + 0.5D))
                    && this.level().getFluidState(c).isEmpty()) {
                return c;
            }
        }
        return null;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean ok = super.doHurtTarget(target);
        if (ok && target instanceof LivingEntity le) {
            le.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0));
            this.playSound(ModSounds.SCREAM.get(), 2.4F, 1.0F);
        }
        return ok;
    }

    // ------------------------------------------------------------------ sonidos

    @Override
    protected SoundEvent getAmbientSound() {
        int r = this.random.nextInt(3);
        return r == 0 ? ModSounds.WHISPER.get() : r == 1 ? ModSounds.BREATH.get() : ModSounds.LAUGH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected float getSoundVolume() {
        return 1.8F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource src) {
        return ModSounds.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(ModSounds.STEP.get(), 0.5F, 0.8F + this.random.nextFloat() * 0.3F);
    }
}
