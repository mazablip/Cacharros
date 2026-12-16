package com.cacharros;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Erizo eléctrico: pacífico, pero si lo golpeas se hace bola y electrocuta a todo el que se acerque. */
public class Chispin extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> CURLED =
            SynchedEntityData.defineId(Chispin.class, EntityDataSerializers.BOOLEAN);
    public static final int CURL_TICKS = 80;

    private int curlTicks;
    private float curl;
    private float curlOld;

    public Chispin(EntityType<? extends Chispin> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CURLED, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.9));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    public boolean isCurled() {
        return entityData.get(CURLED);
    }

    public float curl(float partial) {
        return Mth.lerp(partial, curlOld, curl);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && isAlive()) {
            if (!isCurled()) {
                playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 0.8f, 1.8f);
            }
            curlTicks = CURL_TICKS;
            entityData.set(CURLED, true);
            if (source.getEntity() instanceof LivingEntity attacker && attacker != this
                    && level() instanceof ServerLevel server) {
                Armors.zap(server, attacker, 3, null);
            }
        }
        return hurt;
    }

    @Override
    public void tick() {
        super.tick();
        curlOld = curl;
        curl += ((isCurled() ? 1f : 0f) - curl) * 0.3f;
        if (level().isClientSide) {
            if (random.nextInt(isCurled() ? 2 : 30) == 0) {
                level().addParticle(ParticleTypes.ELECTRIC_SPARK, getRandomX(0.6), getY() + 0.3 + random.nextDouble() * 0.4,
                        getRandomZ(0.6), 0, 0.02, 0);
            }
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || !isCurled()) return;
        if (--curlTicks <= 0) {
            entityData.set(CURLED, false);
            return;
        }
        if (curlTicks % 10 == 0 && level() instanceof ServerLevel server) {
            for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.6),
                    e -> e != this && e.isAlive() && !(e instanceof Chispin)
                            && !(e instanceof Player player && Armors.worn(player, Armors.TORMENTA) == 4))) {
                Armors.zap(server, target, 2, null);
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RABBIT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RABBIT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RABBIT_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.6f + random.nextFloat() * 0.2f;
    }
}
