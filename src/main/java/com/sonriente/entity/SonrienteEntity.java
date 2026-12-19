package com.sonriente.entity;

import com.sonriente.network.ModNetwork;
import com.sonriente.network.ScarePacket;
import com.sonriente.registry.ModItems;
import com.sonriente.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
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
import net.minecraftforge.network.PacketDistributor;

/**
 * La criatura: gusano negro de espinas con cabeza de carne que grita.
 * - Muy rapida. Se congela solo mientras la estas mirando.
 * - Te caza, abre puertas, se teletransporta a tu espalda, grita sin parar.
 * - Debilidad: agua bendita (daño + paralisis) y rosario (la repele / la paraliza).
 */
public class SonrienteEntity extends Monster {

    private static final EntityDataAccessor<Boolean> WATCHED =
            SynchedEntityData.defineId(SonrienteEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> STUNNED =
            SynchedEntityData.defineId(SonrienteEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Boolean> STARING =
            SynchedEntityData.defineId(SonrienteEntity.class, EntityDataSerializers.BOOLEAN);

    private static final String K_MUSIC_UNTIL = "sonriente_music_until";
    private static final String K_MUSIC_KIND = "sonriente_music_kind";
    private static final String K_BEAT = "sonriente_beat";
    private static final String K_SCARE = "sonriente_scare";

    private static final int AMBIENT_TICKS = 960;  // 48 s
    private static final int CHASE_TICKS = 384;    // 19.2 s

    private int teleportCooldown = 200;
    private int stunTicks = 0;
    private int stareTicks = 0;
    private int stareCooldown = 0;

    public SonrienteEntity(EntityType<? extends SonrienteEntity> type, Level level) {
        super(type, level);
        this.xpReward = 40;
        if (this.getNavigation() instanceof GroundPathNavigation nav) nav.setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 100.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.50D)      // muyyy rapido
                .add(Attributes.ATTACK_DAMAGE, 9.0D)
                .add(Attributes.FOLLOW_RANGE, 56.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9D)
                .add(Attributes.ARMOR, 4.0D);
    }

    public static boolean checkSonrienteSpawn(EntityType<SonrienteEntity> type, ServerLevelAccessor level,
                                              MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (!Monster.checkMonsterSpawnRules(type, level, reason, pos, random)) return false;
        if (reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND) return true;
        if (random.nextInt(3) != 0) return false;
        return level.getEntitiesOfClass(SonrienteEntity.class, new AABB(pos).inflate(96.0D)).isEmpty();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, false));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.8D, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 32.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, null));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(WATCHED, false);
        this.entityData.define(STUNNED, false);
        this.entityData.define(STARING, false);
    }

    public boolean isWatched() { return this.entityData.get(WATCHED); }
    public boolean isStunned() { return this.entityData.get(STUNNED); }
    public boolean isStaring() { return this.entityData.get(STARING); }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || this.entityData.get(WATCHED) || this.entityData.get(STUNNED) || this.entityData.get(STARING);
    }

    /** Paraliza a la criatura (rosario / agua bendita). */
    public void stun(int ticks) {
        this.stunTicks = Math.max(this.stunTicks, ticks);
        this.entityData.set(STUNNED, true);
        this.getNavigation().stop();
        this.playSound(ModSounds.HURT.get(), 3.0F, 0.7F);
    }

    public void holyHit(float damage, int stunTicks) {
        this.hurt(this.damageSources().magic(), damage);
        this.setSecondsOnFire(5);
        this.stun(stunTicks);
    }

    /** Los huecos de techo bajo no la lastiman (es altisima). */
    @Override
    public boolean isInvulnerableTo(DamageSource src) {
        return src.is(DamageTypes.IN_WALL) || super.isInvulnerableTo(src);
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (this.stareTicks > 0) endStare(false);
        return super.hurt(src, amount);
    }

    /** Al detectarte se queda inmovil MIRANDOTE fijo unos segundos, y despues carga a toda velocidad. */
    @Override
    public void setTarget(LivingEntity t) {
        if (!this.level().isClientSide && t instanceof Player && this.getTarget() == null
                && this.stareCooldown <= 0 && this.distanceTo(t) > 10.0D && !isStunned()) {
            startStare();
        }
        super.setTarget(t);
    }

    private void startStare() {
        this.stareTicks = 90;
        this.entityData.set(STARING, true);
        this.getNavigation().stop();
        ServerLevel sl = (ServerLevel) this.level();
        long now = sl.getGameTime();
        for (ServerPlayer sp : sl.players()) {
            if (sp.isSpectator() || this.distanceTo(sp) > 48.0D) continue;
            sp.connection.send(new ClientboundStopSoundPacket(ModSounds.MUSIC_AMBIENT.getId(), null));
            sp.playNotifySound(ModSounds.MUSIC_STARE.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
            sp.playNotifySound(ModSounds.EAS.get(), SoundSource.HOSTILE, 0.6F, 1.0F);
            sp.getPersistentData().putInt(K_MUSIC_KIND, 3);
            sp.getPersistentData().putLong(K_MUSIC_UNTIL, now + 140L);
        }
    }

    private void endStare(boolean charge) {
        this.stareTicks = 0;
        this.entityData.set(STARING, false);
        this.stareCooldown = 600;
        if (charge) this.playSound(ModSounds.SCREAM.get(), 4.0F, 0.9F);
    }

    /** Gira el cuerpo y la cabeza hacia el jugador mas cercano (la mirada fija). */
    private void faceNearestPlayer() {
        Player p = this.level().getNearestPlayer(this, 48.0D);
        if (p == null) return;
        double dx = p.getX() - this.getX(), dz = p.getZ() - this.getZ(), dy = p.getEyeY() - this.getEyeY();
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        float pitch = (float) (-(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * (180.0D / Math.PI)));
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
        this.setXRot(pitch);
    }

    // ------------------------------------------------------------------ logica

    @Override
    public void tick() {
        if (!this.level().isClientSide) {
            if (this.tickCount % 2 == 0) updateSight();
            if (this.stareCooldown > 0) this.stareCooldown--;
            if (this.stareTicks > 0) {
                this.stareTicks--;
                if (this.stareTicks == 0) endStare(true);
            }
            if (isWatched() || isStaring()) faceNearestPlayer();
            if (this.stunTicks > 0) {
                this.stunTicks--;
                if (this.tickCount % 12 == 0) {
                    this.playSound(ModSounds.HURT.get(), 2.5F, 0.7F + this.random.nextFloat() * 0.5F);
                    ((ServerLevel) this.level()).sendParticles(ParticleTypes.SMOKE, getX(), getY() + 2.5D, getZ(), 6, 0.3D, 0.5D, 0.3D, 0.02D);
                }
                if (this.stunTicks == 0) this.entityData.set(STUNNED, false);
            }
        }
        super.tick();
        if (!this.level().isClientSide && this.tickCount % 5 == 0) horrorTick();
    }

    private boolean isLookedAtBy(Player p) {
        Vec3 look = p.getViewVector(1.0F).normalize();
        Vec3 to = this.getEyePosition().subtract(p.getEyePosition());
        if (to.lengthSqr() < 1.0E-4) return true;
        return look.dot(to.normalize()) > 0.55D && p.hasLineOfSight(this);
    }

    private static boolean holdsRosary(Player p) {
        return p.getMainHandItem().is(ModItems.ROSARY.get()) || p.getOffhandItem().is(ModItems.ROSARY.get());
    }

    private void updateSight() {
        boolean frozen = false;
        for (Player p : this.level().players()) {
            if (p.isSpectator()) continue;
            double d = this.distanceTo(p);
            if (d > 64.0D) continue;
            if (holdsRosary(p) && d < 8.0D) rosaryRepel(p);
            if (isLookedAtBy(p)) {
                if (d > 2.5D) frozen = true;
                if (p instanceof ServerPlayer sp) onSeenBy(sp, d);
            }
        }
        if (frozen != this.entityData.get(WATCHED)) {
            this.entityData.set(WATCHED, frozen);
            if (frozen) this.getNavigation().stop();
        }
    }

    private void rosaryRepel(Player p) {
        Vec3 away = this.position().subtract(p.position());
        away = new Vec3(away.x, 0, away.z);
        if (away.lengthSqr() < 1.0E-4D) return;
        away = away.normalize().scale(0.6D);
        this.setDeltaMovement(away.x, this.getDeltaMovement().y, away.z);
        this.hurtMarked = true;
        this.getNavigation().stop();
        if (this.tickCount % 20 == 0) {
            this.hurt(this.damageSources().magic(), 3.0F);
            ((ServerLevel) this.level()).sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.5D, getZ(), 8, 0.4D, 0.8D, 0.4D, 0.02D);
            this.playSound(ModSounds.HURT.get(), 2.5F, 0.8F + this.random.nextFloat() * 0.4F);
        }
    }

    private void onSeenBy(ServerPlayer sp, double d) {
        long now = this.level().getGameTime();
        CompoundTag data = sp.getPersistentData();
        if (d < 32.0D && now >= data.getLong(K_SCARE)) {
            data.putLong(K_SCARE, now + 500L);
            sp.playNotifySound(ModSounds.JUMPSCARE.get(), SoundSource.HOSTILE, 1.0F, 0.95F + this.random.nextFloat() * 0.1F);
            sp.playNotifySound(ModSounds.STATIC.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new ScarePacket(22, false));
            sp.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, false, false));
            if (d < 14.0D) sp.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0, false, false));
            if (this.getTarget() == null && !sp.isCreative()) this.setTarget(sp);
        }
    }

    private void horrorTick() {
        ServerLevel sl = (ServerLevel) this.level();
        long now = sl.getGameTime();
        Player victim = null;
        boolean anyoneWatching = this.entityData.get(WATCHED);

        for (ServerPlayer sp : sl.players()) {
            if (sp.isSpectator()) continue;
            double d = this.distanceTo(sp);
            if (d > 48.0D) continue;
            CompoundTag data = sp.getPersistentData();

            boolean chase = this.getTarget() == sp && d < 26.0D && !isStaring();
            long until = data.getLong(K_MUSIC_UNTIL);
            int kind = data.getInt(K_MUSIC_KIND);
            if (chase && (kind != 2 || now >= until)) {
                sp.connection.send(new ClientboundStopSoundPacket(ModSounds.MUSIC_AMBIENT.getId(), null));
                sp.connection.send(new ClientboundStopSoundPacket(ModSounds.MUSIC_STARE.getId(), null));
                sp.playNotifySound(ModSounds.MUSIC_CHASE.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
                data.putInt(K_MUSIC_KIND, 2);
                data.putLong(K_MUSIC_UNTIL, now + CHASE_TICKS);
            } else if (!chase && now >= until && d < 40.0D) {
                sp.playNotifySound(ModSounds.MUSIC_AMBIENT.get(), SoundSource.AMBIENT, 0.9F, 1.0F);
                data.putInt(K_MUSIC_KIND, 1);
                data.putLong(K_MUSIC_UNTIL, now + AMBIENT_TICKS);
            }

            if (d < 16.0D && now >= data.getLong(K_BEAT)) {
                sp.playNotifySound(ModSounds.HEARTBEAT.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
                data.putLong(K_BEAT, now + (long) (12 + d * 3.0D));
            }
            if (this.getTarget() == sp) victim = sp;
        }

        // gritos constantes mientras te caza (varias variantes, tono aleatorio)
        if (this.isAggressive() && !isStunned() && !isStaring() && this.random.nextInt(7) == 0) {
            this.playSound(ModSounds.SCREAM.get(), 3.0F, 0.85F + this.random.nextFloat() * 0.35F);
        }
        // teletransporte a tu espalda
        if (this.teleportCooldown > 0) this.teleportCooldown -= 5;
        if (victim != null && !anyoneWatching && !isStunned() && this.teleportCooldown <= 0
                && this.distanceTo(victim) > 18.0D && this.random.nextInt(6) == 0) {
            teleportBehind(victim);
        }
    }

    private void teleportBehind(Player p) {
        Vec3 back = p.getLookAngle().multiply(1, 0, 1);
        if (back.lengthSqr() < 1.0E-4) return;
        back = back.normalize().scale(-(9 + this.random.nextInt(5)));
        double tx = p.getX() + back.x + (this.random.nextDouble() - 0.5D) * 4.0D;
        double tz = p.getZ() + back.z + (this.random.nextDouble() - 0.5D) * 4.0D;
        BlockPos pos = findStandable(BlockPos.containing(tx, p.getY(), tz));
        if (pos == null) return;
        this.getNavigation().stop();
        this.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, this.random.nextFloat() * 360F, 0F);
        this.teleportCooldown = 300;
        this.level().playSound(null, pos, ModSounds.SCREAM.get(), SoundSource.HOSTILE, 3.0F, 0.9F);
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
            le.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 140, 0));
            this.playSound(ModSounds.SCREAM.get(), 3.0F, 1.0F);
        }
        return ok;
    }

    // ------------------------------------------------------------------ sonidos

    @Override
    protected SoundEvent getAmbientSound() {
        int r = this.random.nextInt(5);
        return r == 0 ? ModSounds.WHISPER.get() : r == 1 ? ModSounds.BREATH.get()
                : r == 2 ? ModSounds.HOWL.get() : r == 3 ? ModSounds.STATIC.get() : ModSounds.SCREAM.get();
    }

    @Override
    public int getAmbientSoundInterval() { return 70; }

    @Override
    protected float getSoundVolume() { return 3.0F; }

    @Override
    protected SoundEvent getHurtSound(DamageSource src) { return ModSounds.HURT.get(); }

    @Override
    protected SoundEvent getDeathSound() { return ModSounds.DEATH.get(); }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(ModSounds.STEP.get(), 0.6F, 0.7F + this.random.nextFloat() * 0.3F);
    }
}
