package com.cacharros;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Fantasmita tímido: se gana con velas, se tiñe con tintes y flota detrás de ti. */
public class Fantasmita extends TamableAnimal {
    private static final byte HAPPY_EVENT = 93;
    public static final int HAPPY_TICKS = 24;
    private static final EntityDataAccessor<Integer> COLOR =
            SynchedEntityData.defineId(Fantasmita.class, EntityDataSerializers.INT);

    /** Animaciones, solo en el cliente. */
    private int happy;
    private float shy;
    private float shyOld;

    public Fantasmita(EntityType<? extends Fantasmita> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FLYING_SPEED, 0.45)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(COLOR, -1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new TemptGoal(this, 0.8, Ingredient.of(ItemTags.CANDLES), false));
        goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.1, 5, 2));
        goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
    }

    // ---------- color ----------

    /** Tinte aplicado, o null si conserva su blanco natural. */
    public DyeColor color() {
        int id = entityData.get(COLOR);
        return id < 0 ? null : DyeColor.byId(id);
    }

    public void setColor(DyeColor color) {
        entityData.set(COLOR, color == null || color == DyeColor.WHITE ? -1 : color.getId());
    }

    // ---------- interacción ----------

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isTame()) {
            if (!stack.is(ItemTags.CANDLES)) return super.mobInteract(player, hand);
            if (!level().isClientSide) {
                usePlayerItem(player, hand, stack);
                if (random.nextInt(2) == 0) {
                    tame(player);
                    setPersistenceRequired();
                    getNavigation().stop();
                    level().broadcastEntityEvent(this, (byte) 7);
                    level().broadcastEntityEvent(this, HAPPY_EVENT);
                    playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 1.4f);
                } else {
                    level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!isOwnedBy(player)) return super.mobInteract(player, hand);

        if (stack.getItem() instanceof DyeItem dye) {
            if (!level().isClientSide) {
                setColor(dye.getDyeColor());
                usePlayerItem(player, hand, stack);
                playSound(SoundEvents.DYE_USE, 1f, 1.3f);
                int rgb = dye.getDyeColor().getTextureDiffuseColor();
                ((ServerLevel) level()).sendParticles(new DustParticleOptions(new Vector3f(
                                (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f), 1.2f),
                        getX(), getY() + 0.4, getZ(), 24, 0.3, 0.35, 0.3, 0);
                level().broadcastEntityEvent(this, HAPPY_EVENT);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level().isClientSide) {
            if (player.isSecondaryUseActive()) {
                setOrderedToSit(!isOrderedToSit());
                setInSittingPose(isOrderedToSit());
                getNavigation().stop();
            } else {
                // Caricia.
                heal(2);
                level().broadcastEntityEvent(this, HAPPY_EVENT);
                playSound(SoundEvents.ALLAY_ITEM_GIVEN, 0.8f, 1.6f);
                ((ServerLevel) level()).sendParticles(ParticleTypes.HEART, getX(), getY() + 0.8, getZ(),
                        3, 0.25, 0.1, 0.25, 0);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == HAPPY_EVENT) happy = HAPPY_TICKS;
        else super.handleEntityEvent(id);
    }

    public float happy(float partial) {
        return happy > 0 ? 1 - (happy - partial) / HAPPY_TICKS : 0;
    }

    public float shy(float partial) {
        return shyOld + (shy - shyOld) * partial;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        if (happy > 0) happy--;
        // Un fantasmita salvaje se tapa la cara si le miras sin ofrecerle una vela.
        shyOld = shy;
        shy += ((isTame() || !beingWatched() ? 0 : 1) - shy) * 0.2f;
        if (isTame()) {
            float yaw = yBodyRot * ((float) Math.PI / 180);
            if (tickCount % 3 == 0) {
                level().addParticle(ParticleTypes.SMALL_FLAME, getX() - Math.sin(yaw) * 0.36, getY() + 0.46,
                        getZ() + Math.cos(yaw) * 0.36, 0, 0.002, 0);
            }
            if (random.nextInt(40) == 0) {
                level().addParticle(ParticleTypes.END_ROD, getRandomX(1), getRandomY(), getRandomZ(1), 0, 0.01, 0);
            }
        }
    }

    private boolean beingWatched() {
        Player player = level().getNearestPlayer(this, 7);
        if (player == null || player.getMainHandItem().is(ItemTags.CANDLES)
                || player.getOffhandItem().is(ItemTags.CANDLES)) {
            return false;
        }
        Vec3 to = position().add(0, getBbHeight() / 2, 0).subtract(player.getEyePosition()).normalize();
        return to.dot(player.getLookAngle()) > 0.96 && player.hasLineOfSight(this);
    }

    // ---------- varios ----------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Color", entityData.get(COLOR));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Color")) entityData.set(COLOR, tag.getInt("Color"));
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
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM;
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

    @Override
    protected float getSoundVolume() {
        return 0.5f;
    }
}
