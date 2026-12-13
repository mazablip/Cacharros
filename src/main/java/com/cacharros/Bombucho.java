package com.cacharros;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Bomba con patas. Enciende la mecha al acercarse; lanzada con el guante, explota al chocar. */
public class Bombucho extends Monster {
    public static final int FUSE = 30;
    private static final EntityDataAccessor<Integer> LIT =
            SynchedEntityData.defineId(Bombucho.class, EntityDataSerializers.INT);
    private int disarmed;

    public Bombucho(EntityType<? extends Bombucho> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 12)
                .add(Attributes.MOVEMENT_SPEED, 0.27);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LIT, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        return false; // no muerde, solo explota
    }

    public int litTicks() {
        return entityData.get(LIT);
    }

    /** Mientras el guante lo controla no se enciende solo. */
    public void disarm() {
        disarmed = 10;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            // Chispas en la mecha; muchas más si está encendida.
            if (litTicks() > 0 || random.nextInt(6) == 0) {
                level().addParticle(ParticleTypes.SMALL_FLAME, getX(), getY() + 1.15, getZ(),
                        random.nextGaussian() * 0.02, 0.02, random.nextGaussian() * 0.02);
            }
            if (litTicks() > 0) level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 1.2, getZ(), 0, 0.04, 0);
            return;
        }
        if (!isAlive()) return;
        if (disarmed > 0) {
            disarmed--;
            entityData.set(LIT, 0);
            return;
        }
        boolean close = getTarget() != null && getTarget().isAlive() && distanceTo(getTarget()) < 2.8;
        if (close) {
            if (litTicks() == 0) playSound(SoundEvents.TNT_PRIMED, 1f, 1.5f);
            entityData.set(LIT, litTicks() + 1);
            if (litTicks() >= FUSE) explode();
        } else {
            if (litTicks() > 0) entityData.set(LIT, litTicks() - 1);
            // Persigue dando saltitos.
            // Solo salta si ya va andando: saltar parado le impide calcular el camino.
            if (getTarget() != null && onGround() && !getNavigation().isDone() && tickCount % 20 == 0) {
                getJumpControl().jump();
            }
        }
    }

    /** Daña a todo lo cercano, pero nunca rompe bloques. */
    public void explode() {
        if (level().isClientSide || isRemoved()) return;
        discard();
        level().explode(this, getX(), getY() + 0.4, getZ(), 1.7f, Level.ExplosionInteraction.NONE);
    }
}
