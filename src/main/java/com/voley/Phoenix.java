package com.voley;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Ave fénix: inmune al fuego, deja un rastro de llamas al volar y no huye de nadie. Cuando muere arde hasta quedar
 * en cenizas (soltando plumas) y a los {@link #ASH_TICKS} ticks renace; solo muere de verdad si las cenizas se mojan
 * (o con /kill). Si le golpean se enfada: vuela alrededor y escupe {@link PhoenixFire}.
 */
public class Phoenix extends FlyingBird {
    private static final EntityDataAccessor<Boolean> ASHES = SynchedEntityData.defineId(Phoenix.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ANGRY = SynchedEntityData.defineId(Phoenix.class, EntityDataSerializers.BOOLEAN);
    /** Ticks que sigue enfadado después del último golpe. */
    private static final int ANGER_TICKS = 600;
    private static final int SPIT_EVERY = 40;
    private static final Flight FLIGHT = new Flight(0.32, 5f, 11f, 3.0, 100, 900, 0.15, 0.14, 8f, 35f);
    public static final int ASH_TICKS = 200;

    private int ashTime;
    // Enfado (servidor).
    private LivingEntity angryAt;
    private int anger;
    private int spitCooldown;
    private double orbit;

    public Phoenix(EntityType<? extends Phoenix> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    public boolean inAshes() {
        return entityData.get(ASHES);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ASHES, false);
        builder.define(ANGRY, false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (inAshes()) tag.putInt("Ashes", ashTime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(ASHES, tag.contains("Ashes"));
        ashTime = tag.getInt("Ashes");
    }

    // ---------- Vuelo ----------

    @Override
    protected Flight flight() {
        return FLIGHT;
    }

    @Override
    protected int nextRest() {
        return 120 + random.nextInt(200);
    }

    @Override
    protected void registerGoals() {
        addGroundGoals(0.7);
    }

    /** Vuelta amplia con subidas y bajadas, y a posarse. */
    @Override
    public void takeOff() {
        if (inAshes()) return;
        Vec3 from = position();
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        int turn = random.nextBoolean() ? 1 : -1;
        double radius = 7 + random.nextDouble() * 4;
        Vec3 center = from.add(new Vec3(-ahead.z, 0, ahead.x).scale(turn * radius)).add(ahead.scale(3));
        double ground = loaded(center.x, center.z) ? surface(center.x, center.z) : from.y;
        double top = Math.max(from.y, ground + 9 + random.nextDouble() * 6);
        double angle = Math.atan2(from.z - center.z, from.x - center.x);
        List<Vec3> points = new ArrayList<>();
        Vec3 last = from;
        for (int i = 1, n = 10 + random.nextInt(8); i <= n; i++) {
            angle += turn * Math.PI / 4;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            if (!loaded(x, z)) continue;
            Vec3 point = new Vec3(x, Math.min(top, from.y + i * 2) + Math.sin(i * 1.2) * 1.5, z);
            if (!clear(last, point)) continue;
            points.add(point);
            last = point;
        }
        takeOff(points, findPerch(new Vec3(center.x, Math.min(from.y, ground) + 4, center.z)));
    }

    /** En las vueltas basta con pasar por encima o por debajo. */
    @Override
    protected boolean reached(Vec3 point) {
        return Math.hypot(point.x - getX(), point.z - getZ()) < FLIGHT.arrive();
    }

    @Override
    protected float flapAmplitude(double dy) {
        if (state() == LANDING || dy > 0.05) return 1.0f;
        return (tickCount + getId() * 7) % 100 < 45 ? 0.85f : 0f;
    }

    @Override
    protected float flapSpeed(double dy) {
        return state() == LANDING ? 0.4f : 0.25f;
    }

    @Override
    protected void flapNoise(boolean braking, double up) {
        if (airTime % (braking ? 15 : 25) == 1) playSound(Voley.PHOENIX_FLAP, 0.5f, 0.9f + random.nextFloat() * 0.2f);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(2.4, 0.8, 2.4);
    }

    // ---------- No se posa en nadie ----------

    @Override
    protected void tryPerch(Player player) {
    }

    @Override
    public Vec3 perchPoint(Player host, float partial) {
        return host.getPosition(partial);
    }

    // ---------- Cenizas ----------

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && !inAshes() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            burn();
            return;
        }
        super.die(source);
    }

    private void burn() {
        calmDown();
        if (level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            spawnAtLocation(new ItemStack(Voley.PHOENIX_FEATHER, 1 + random.nextInt(3)));
        }
        setHealth(getMaxHealth());
        entityData.set(ASHES, true);
        ashTime = ASH_TICKS;
        getNavigation().stop();
        setState(GROUND);
        setNoGravity(false);
        setDeltaMovement(0, Math.min(getDeltaMovement().y, 0), 0);
        burst(ParticleTypes.FLAME, 60, 0.12);
        burst(ParticleTypes.LARGE_SMOKE, 20, 0.04);
    }

    private void reborn() {
        entityData.set(ASHES, false);
        setHealth(getMaxHealth());
        burst(ParticleTypes.FLAME, 80, 0.2);
        burst(ParticleTypes.LAVA, 14, 0.1);
        playSound(Voley.PHOENIX_REBIRTH, 1.2f, 1f);
        takeOff();
    }

    private void burst(ParticleOptions particle, int count, double speed) {
        ((ServerLevel) level()).sendParticles(particle, getX(), getY() + 0.4, getZ(), count, 0.25, 0.25, 0.25, speed);
    }

    // ---------- Enfado ----------

    public boolean isAngry() {
        return entityData.get(ANGRY);
    }

    public LivingEntity angryAt() {
        return angryAt;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && !inAshes() && source.getEntity() instanceof LivingEntity attacker) provoke(attacker);
        return hurt;
    }

    private void provoke(LivingEntity attacker) {
        // Si le ataca una mascota, va a por el dueño.
        if (attacker instanceof FlyingBird bird && bird.owner != null) {
            Player master = level().getPlayerByUUID(bird.owner);
            if (master != null) attacker = master;
        }
        if (attacker == this || !canFight(attacker)) return;
        if (!isAngry()) spitCooldown = 15;
        angryAt = attacker;
        anger = ANGER_TICKS;
        entityData.set(ANGRY, true);
    }

    private boolean canFight(LivingEntity target) {
        if (level().getDifficulty() == Difficulty.PEACEFUL || !target.isAlive() || target.level() != level()) return false;
        return !(target instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    private void calmDown() {
        angryAt = null;
        anger = 0;
        entityData.set(ANGRY, false);
    }

    /** Da vueltas por encima de quien le ha pegado y le escupe fuego cuando lo tiene a la vista. */
    private void fight() {
        if (!airborne()) takeOff(List.of(), null);
        airTime++;
        fallDistance = 0;
        orbit += 0.045;
        Vec3 goal = angryAt.position().add(Math.cos(orbit) * 7, 4, Math.sin(orbit) * 7);
        double flat = Math.hypot(goal.x - getX(), goal.z - getZ());
        double up = steer(goal, goal.y - getY(), 12f, Mth.clamp(flat * 0.1, 0.1, 0.38), 0.22, 0.25);
        setState(FLYING);
        flapNoise(false, up);
        // La cabeza, hacia la presa.
        yHeadRot = (float) (Mth.atan2(angryAt.getZ() - getZ(), angryAt.getX() - getX()) * Mth.RAD_TO_DEG) - 90f;
        if (--spitCooldown <= 0 && distanceToSqr(angryAt) < 20 * 20 && hasLineOfSight(angryAt)) spit(angryAt);
    }

    private void spit(LivingEntity target) {
        spitCooldown = SPIT_EVERY;
        Vec3 toward = target.position().subtract(position()).multiply(1, 0, 1).normalize();
        Vec3 mouth = position().add(toward.scale(1.2)).add(0, 1.2, 0);
        Vec3 aim = target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(mouth).normalize();
        PhoenixFire fire = new PhoenixFire(Voley.PHOENIX_FIRE, level());
        fire.setOwner(this);
        fire.setPos(mouth.x, mouth.y, mouth.z);
        fire.setDeltaMovement(aim.scale(0.8));
        level().addFreshEntity(fire);
        playSound(SoundEvents.BLAZE_SHOOT, 1f, 0.9f + random.nextFloat() * 0.2f);
    }

    /** Las cenizas no se pueden golpear más. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return (inAshes() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean isPushable() {
        return !inAshes() && super.isPushable();
    }

    @Override
    protected boolean busy() {
        return inAshes();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (inAshes()) {
            if (isInWater()) {
                // Mojadas no hay quien las encienda.
                playSound(SoundEvents.FIRE_EXTINGUISH, 1f, 1f);
                burst(ParticleTypes.LARGE_SMOKE, 30, 0.05);
                setHealth(0);
                die(damageSources().drown());
            } else if (--ashTime <= 0) {
                reborn();
            }
            return;
        }
        if (angryAt != null) {
            if (--anger > 0 && canFight(angryAt) && distanceToSqr(angryAt) < 48 * 48) {
                fight();
                return;
            }
            calmDown();
        }
        if (airborne()) {
            fly();
            return;
        }
        if (isInWater() || (!onGround() && fallDistance > 1.5f) || --rest <= 0) takeOff();
    }

    // ---------- Llamas (cliente) ----------

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        if (inAshes()) {
            if (random.nextInt(4) == 0) spark(ParticleTypes.SMOKE, 0, 0.3, 0.35, 0.02);
            if (random.nextInt(12) == 0) spark(ParticleTypes.SMALL_FLAME, 0, 0.3, 0.3, 0.01);
        } else if (airborne()) {
            // Rastro desde la cola.
            for (int i = 0; i < 2; i++) spark(ParticleTypes.SMALL_FLAME, -0.7 - random.nextDouble() * 0.5, 0.45, 0.2, 0);
            if (random.nextInt(5) == 0) spark(ParticleTypes.FLAME, -1.0, 0.45, 0.25, 0);
        } else if (random.nextInt(10) == 0) {
            spark(ParticleTypes.SMALL_FLAME, -0.5, 0.5, 0.3, 0.01);
        }
    }

    private void spark(ParticleOptions particle, double along, double height, double spread, double rise) {
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        level().addParticle(particle, getX() - Mth.sin(yaw) * along + (random.nextDouble() - 0.5) * spread,
                getY() + height + (random.nextDouble() - 0.5) * spread,
                getZ() + Mth.cos(yaw) * along + (random.nextDouble() - 0.5) * spread, 0, rise, 0);
    }

    // ---------- Sonidos ----------

    @Override
    protected SoundEvent getAmbientSound() {
        return inAshes() ? null : Voley.PHOENIX_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Voley.PHOENIX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Voley.PHOENIX_DEATH;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }
}
