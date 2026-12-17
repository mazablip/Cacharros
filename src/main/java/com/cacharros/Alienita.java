package com.cacharros;

import java.util.function.Predicate;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

/** Alienita: sale de un platillo, tiene unos muslos que dan patadas enormes y se domestica con pescado. */
public class Alienita extends TamableAnimal {
    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(Alienita.class, EntityDataSerializers.INT);
    public static final byte HAPPY_EVENT = 94;
    private static final int HAPPY_TICKS = 24;

    private int happy;

    public Alienita(EntityType<? extends Alienita> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.ATTACK_KNOCKBACK, 1.4)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANT, 0);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, SpawnGroupData data) {
        entityData.set(VARIANT, random.nextInt(4));
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    public int variant() {
        return Math.floorMod(entityData.get(VARIANT), 4);
    }

    private static boolean holdsFish(LivingEntity entity) {
        return entity.getMainHandItem().is(ItemTags.FISHES) || entity.getOffhandItem().is(ItemTags.FISHES);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, true) {
            @Override
            public boolean canUse() {
                return isTame() && !isOrderedToSit() && super.canUse();
            }
        });
        goalSelector.addGoal(3, new TemptGoal(this, 1.0, Ingredient.of(ItemTags.FISHES), false) {
            @Override
            public boolean canUse() {
                return !isTame() && super.canUse();
            }
        });
        goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.2, 7, 2));
        Predicate<LivingEntity> scary = e -> !isTame() && !holdsFish(e);
        goalSelector.addGoal(5, new AvoidEntityGoal<>(this, Player.class, 10, 1.0, 1.3, scary));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Monster.class, true,
                e -> isTame() && !isOrderedToSit() && !(e instanceof Creeper)));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isTame()) {
            if (!stack.is(ItemTags.FISHES)) return super.mobInteract(player, hand);
            if (!level().isClientSide) {
                usePlayerItem(player, hand, stack);
                if (random.nextInt(3) == 0) {
                    tame(player);
                    setPersistenceRequired();
                    navigation.stop();
                    setTarget(null);
                    level().broadcastEntityEvent(this, (byte) 7);
                    level().broadcastEntityEvent(this, HAPPY_EVENT);
                    playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1f, 1.6f);
                } else {
                    level().broadcastEntityEvent(this, (byte) 6);
                    playSound(SoundEvents.CAT_BEG_FOR_FOOD, 1f, 1.5f);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!isOwnedBy(player)) return super.mobInteract(player, hand);
        if (stack.is(ItemTags.FISHES) && getHealth() < getMaxHealth()) {
            if (!level().isClientSide) {
                usePlayerItem(player, hand, stack);
                heal(6);
                level().broadcastEntityEvent(this, HAPPY_EVENT);
                playSound(SoundEvents.GENERIC_EAT, 1f, 1.5f);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level().isClientSide) {
            if (player.isSecondaryUseActive()) {
                setOrderedToSit(!isOrderedToSit());
                setInSittingPose(isOrderedToSit());
                navigation.stop();
                setTarget(null);
            } else {
                level().broadcastEntityEvent(this, HAPPY_EVENT);
                ((ServerLevel) level()).sendParticles(ParticleTypes.HEART, getX(), getY() + 1.3, getZ(),
                        3, 0.3, 0.1, 0.3, 0);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == HAPPY_EVENT) happy = HAPPY_TICKS;
        else super.handleEntityEvent(id);
    }

    /** 0..1 durante el saltito de alegría. */
    public float happy(float partial) {
        return happy > 0 ? 1 - (happy - partial) / HAPPY_TICKS : 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (happy > 0) happy--;
            // Brillitos alrededor de las antenas (más si es tuya).
            if (random.nextInt(isTame() ? 14 : 60) == 0) {
                double yaw = yBodyRot * Math.PI / 180;
                level().addParticle(ParticleTypes.END_ROD, getX() + (random.nextDouble() - 0.5) * 0.7,
                        getY() + 1.55 + random.nextDouble() * 0.3, getZ() + (random.nextDouble() - 0.5) * 0.7,
                        0, 0.012, 0);
            }
        } else if (happy > 0) {
            happy--;
        }
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1f, 0.8f);
            if (level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + target.getBbHeight() * 0.5,
                        target.getZ(), 8, 0.3, 0.3, 0.3, 0.2);
            }
        }
        return hit;
    }

    /** Unos muslos así dan saltos enormes y aguantan las caídas. */
    @Override
    protected float getJumpPower() {
        return super.getJumpPower() * 1.45f;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return super.causeFallDamage(distance * 0.3f, multiplier, source);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", entityData.get(VARIANT));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Variant")) entityData.set(VARIANT, tag.getInt("Variant"));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    public boolean canMate(Animal other) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !isTame();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ALLAY_AMBIENT_WITH_ITEM;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ALLAY_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ALLAY_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.5f + random.nextFloat() * 0.2f;
    }
}
