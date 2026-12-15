package com.cacharros;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Dragón de brasa: se doma con carne, se monta, vuela y escupe fuego. */
public class Dragon extends TamableAnimal {
    public static final int MAX_FUEL = 120;
    public static final byte ROAR = 90;
    public static final byte ROLL_LEFT = 91;
    public static final byte ROLL_RIGHT = 92;
    private int actionCooldown;
    private int rollTicks;
    private int rollSide;
    private static final EntityDataAccessor<Boolean> BREATHING =
            SynchedEntityData.defineId(Dragon.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> FUEL =
            SynchedEntityData.defineId(Dragon.class, EntityDataSerializers.INT);

    /** Teclas del jinete; solo las rellena el cliente que lo controla. */
    public boolean inputJump;
    public boolean inputBoost;

    private boolean flying;
    private boolean jumpHeld;
    private double speed;
    private int takeoff;
    private float stamina = 100;
    private boolean wantsFire;
    private float fuelFraction;

    public final DragonAnim anim = new DragonAnim();

    public Dragon(EntityType<? extends Dragon> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 80)
                .add(Attributes.ARMOR, 6)
                .add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.STEP_HEIGHT, 1.2);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BREATHING, false);
        builder.define(FUEL, MAX_FUEL);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.1, 10, 4));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
    }

    // ---------- domar y montar ----------

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ItemTags.MEAT);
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
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isFood(stack) && (!isTame() || getHealth() < getMaxHealth())) {
            if (!level().isClientSide) {
                usePlayerItem(player, hand, stack);
                playSound(SoundEvents.GENERIC_EAT, 1f, 0.6f);
                if (isTame()) {
                    heal(15);
                } else if (random.nextInt(3) == 0) {
                    tame(player);
                    setPersistenceRequired();
                    setTarget(null);
                    level().broadcastEntityEvent(this, (byte) 7); // corazones
                    roar();
                } else {
                    level().broadcastEntityEvent(this, (byte) 6); // humo
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isTame() && isOwnedBy(player) && hand == InteractionHand.MAIN_HAND) {
            if (!level().isClientSide) {
                if (player.isSecondaryUseActive()) {
                    setOrderedToSit(!isOrderedToSit());
                    setInSittingPose(isOrderedToSit());
                    getNavigation().stop();
                } else {
                    setOrderedToSit(false);
                    setInSittingPose(false);
                    player.startRiding(this);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player && isOwnedBy(player) ? player : null;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        // La silla sigue el cabeceo y el alabeo del cuerpo.
        float pitch = anim.pitch(1) * Mth.DEG_TO_RAD;
        float roll = (anim.roll(1) + anim.barrel(1)) * Mth.DEG_TO_RAD;
        Vec3 offset = new Vec3(-Mth.sin(roll) * 0.8, Mth.cos(pitch) * Mth.cos(roll) * 0.8, 0.1 - Mth.sin(pitch) * 0.5);
        return offset.add(0, 1.1 + anim.bob(1), 0).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        boolean airborne = isAirborne();
        super.removePassenger(passenger);
        if (!level().isClientSide) {
            wantsFire = false;
            if (airborne && passenger instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200));
            }
        }
        flying = false;
        speed = 0;
    }

    // ---------- vuelo ----------

    /** Ejecuta en el servidor una acción pedida por el jinete. */
    public void perform(byte action) {
        if (actionCooldown > 0) return;
        if (action == ROAR) {
            roar();
        } else if ((action == ROLL_LEFT || action == ROLL_RIGHT) && !onGround()) {
            actionCooldown = 25;
            level().broadcastEntityEvent(this, action);
            playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.5f, 0.7f);
        }
    }

    /** El rugido espanta y debilita a los monstruos cercanos. */
    private void roar() {
        actionCooldown = 60;
        level().broadcastEntityEvent(this, ROAR);
        playSound(SoundEvents.ENDER_DRAGON_GROWL, 1.6f, 1.15f);
        for (Monster monster : level().getEntitiesOfClass(Monster.class, getBoundingBox().inflate(10))) {
            monster.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
            Vec3 away = monster.position().subtract(position()).multiply(1, 0, 1).normalize();
            monster.setDeltaMovement(away.x * 0.9, 0.35, away.z * 0.9);
            monster.hurtMarked = true;
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == ROAR) {
            anim.roar();
        } else if (id == ROLL_LEFT || id == ROLL_RIGHT) {
            rollSide = id == ROLL_LEFT ? 1 : -1;
            rollTicks = DragonAnim.ROLL_TICKS;
            anim.startRoll(id == ROLL_LEFT ? -1 : 1);
        } else {
            super.handleEntityEvent(id);
        }
    }

    public boolean isAirborne() {
        return !onGround() && !isInWater() && level().noCollision(this, getBoundingBox().move(0, -0.7, 0));
    }

    /** Velocidad de crucero actual en bloques por tick (solo en el cliente que pilota). */
    public double flightSpeed() {
        return speed;
    }

    public float stamina() {
        return stamina;
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 input) {
        if (isInWater() && !inputJump) return new Vec3(rider.xxa * 0.4, -0.1, rider.zza);
        return new Vec3(rider.xxa * 0.4, 0, rider.zza > 0 ? rider.zza : rider.zza * 0.4);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED) * (inputBoost ? 1.5f : 1f);
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        // Gira con inercia: un animal grande no da la vuelta al instante.
        float turn = Mth.wrapDegrees(rider.getYRot() - getYRot());
        float max = flying ? 5.5f : 9f;
        setRot(getYRot() + Mth.clamp(turn * 0.25f, -max, max), Mth.clamp(rider.getXRot(), -60, 60) * 0.5f);
        yRotO = yBodyRot = getYRot();
        yHeadRot = getYRot() + Mth.clamp(Mth.wrapDegrees(rider.getYRot() - getYRot()), -50, 50);
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance() && getControllingPassenger() instanceof Player rider) {
            if (!flying && inputJump && !isInWater()) {
                flying = true;
                takeoff = 14;
                jumpHeld = true;
                anim.powerStroke();
                speed = Math.max(speed, 0.2);
            }
            if (flying) {
                fly(rider, input);
                return;
            }
            super.travel(input);
            speed = getDeltaMovement().horizontalDistance();
            return;
        }
        if (getControllingPassenger() == null && !onGround() && !isInWater() && isAirborne()) {
            // Sin jinete baja planeando hasta posarse.
            Vec3 v = getDeltaMovement();
            setDeltaMovement(v.x * 0.96, Math.max(v.y - 0.02, -0.28), v.z * 0.96);
            move(MoverType.SELF, getDeltaMovement());
            calculateEntityAnimation(false);
            return;
        }
        super.travel(input);
    }

    private void fly(Player rider, Vec3 input) {
        float pitch = Mth.clamp(rider.getXRot(), -70, 75);
        boolean forward = input.z > 0;
        boolean brake = input.z < 0;

        // Sin teclas planea; con W acelera a crucero; con S frena hasta quedarse suspendido.
        double target = forward ? 0.95 : brake ? 0 : 0.45;
        speed += (target - speed) * (brake ? 0.08 : speed > target ? 0.008 : 0.035);
        // La gravedad: bajar en picado acelera, subir cuesta velocidad.
        if (speed > 0.2) speed += Math.sin(pitch * Mth.DEG_TO_RAD) * 0.055;
        if (inputBoost && forward && stamina > 1) {
            speed += 0.07;
            stamina -= 1.1f;
        } else {
            stamina = Math.min(100, stamina + 0.45f);
        }
        speed = Mth.clamp(speed, 0, 2.2);

        float yaw = getYRot() * Mth.DEG_TO_RAD;
        float climb = pitch * Mth.DEG_TO_RAD;
        double flat = Math.cos(climb) * speed;
        double side = input.x * 0.45;
        if (rollTicks > 0) {
            side += rollSide * Mth.sin(Mth.PI * rollTicks / DragonAnim.ROLL_TICKS) * 1.3;
            rollTicks--;
        }
        Vec3 wanted = new Vec3(
                -Mth.sin(yaw) * flat + Mth.cos(yaw) * side,
                -Math.sin(climb) * speed,
                Mth.cos(yaw) * flat + Mth.sin(yaw) * side);
        if (inputJump) wanted = wanted.add(0, 0.45, 0);
        // Quieto en el aire se mece con cada aletazo.
        if (speed < 0.2 && !inputJump) wanted = wanted.add(0, Mth.sin(tickCount * 0.3f) * 0.03, 0);

        Vec3 velocity = getDeltaMovement().lerp(wanted, 0.16);
        if (inputJump && !jumpHeld && takeoff == 0 && stamina > 8) {
            velocity = velocity.add(-Mth.sin(yaw) * 0.12, 0.32, Mth.cos(yaw) * 0.12);
            speed = Math.min(2.2, speed + 0.1);
            stamina -= 8;
            anim.powerStroke();
        }
        jumpHeld = inputJump;
        if (takeoff > 0) {
            takeoff--;
            velocity = new Vec3(velocity.x, Math.max(velocity.y, 0.5), velocity.z);
        }
        setDeltaMovement(velocity);
        move(MoverType.SELF, velocity);
        if (horizontalCollision) speed *= 0.6;

        if (takeoff == 0 && (onGround() || isInWater()) && !inputJump) {
            flying = false;
            speed *= 0.4;
            setDeltaMovement(getDeltaMovement().multiply(0.4, 0, 0.4));
        }
        calculateEntityAnimation(false);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    // ---------- fuego ----------

    public void setWantsFire(boolean wants) {
        wantsFire = wants;
    }

    public boolean isBreathing() {
        return entityData.get(BREATHING);
    }

    public float fuel() {
        return entityData.get(FUEL) / (float) MAX_FUEL;
    }

    /** Posición aproximada de la boca. */
    public Vec3 mouthPosition() {
        float yaw = yHeadRot * Mth.DEG_TO_RAD;
        double forward = 4.1;
        double height = 2.3 - anim.fly(1) * 0.8 - Mth.sin(anim.pitch(1) * Mth.DEG_TO_RAD) * 2.6;
        return position().add(-Mth.sin(yaw) * forward, height + anim.bob(1), Mth.cos(yaw) * forward);
    }

    private Vec3 breathDirection() {
        Entity rider = getFirstPassenger();
        return rider != null ? rider.getLookAngle() : getLookAngle();
    }

    private void serverFire() {
        int fuel = entityData.get(FUEL);
        boolean breathing = wantsFire && !isInWater() && getControllingPassenger() != null
                && fuel > (isBreathing() ? 0 : 20);
        entityData.set(BREATHING, breathing);
        if (!breathing) {
            if (tickCount % 2 == 0) entityData.set(FUEL, Math.min(MAX_FUEL, fuel + 1));
            return;
        }
        entityData.set(FUEL, fuel - 1);
        if (tickCount % 4 == 0) burn((Player) getControllingPassenger());
    }

    private void burn(Player rider) {
        ServerLevel level = (ServerLevel) level();
        Vec3 mouth = mouthPosition();
        Vec3 dir = breathDirection();
        double range = 15;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(mouth, mouth.add(dir.scale(range))).inflate(4), e -> canBurn(rider, e))) {
            Vec3 to = target.getBoundingBox().getCenter().subtract(mouth);
            double distance = to.length();
            boolean inCone = distance < 2.5 || distance < range && to.normalize().dot(dir) > 0.9;
            if (!inCone) continue;
            BlockHitResult wall = level.clip(new ClipContext(mouth, target.getBoundingBox().getCenter(),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (wall.getType() != HitResult.Type.MISS) continue;
            target.hurt(level.damageSources().playerAttack(rider), 5);
            target.igniteForSeconds(6);
        }
        // Prende el suelo donde da, respetando la regla mobGriefing.
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) || !rider.mayBuild()) return;
        for (int i = 0; i < 2; i++) {
            Vec3 spread = dir.add((random.nextDouble() - 0.5) * 0.3, (random.nextDouble() - 0.5) * 0.3,
                    (random.nextDouble() - 0.5) * 0.3).normalize();
            BlockHitResult hit = level.clip(new ClipContext(mouth, mouth.add(spread.scale(range)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
            if (hit.getType() == HitResult.Type.MISS) continue;
            BlockPos pos = hit.getBlockPos().relative(hit.getDirection());
            if (level.isEmptyBlock(pos) && level.mayInteract(rider, pos)
                    && BaseFireBlock.canBePlacedAt(level, pos, getDirection())) {
                level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
            }
        }
    }

    private boolean canBurn(Player rider, LivingEntity e) {
        if (e == this || e == rider || !e.isAlive()) return false;
        if (e instanceof OwnableEntity pet && rider.getUUID().equals(pet.getOwnerUUID())) return false;
        return !(e instanceof Player other) || rider.canHarmPlayer(other);
    }

    private void breathEffects() {
        Vec3 mouth = mouthPosition();
        Vec3 dir = breathDirection();
        Vec3 own = new Vec3(getX() - xo, getY() - yo, getZ() - zo);
        for (int i = 0; i < 16; i++) {
            Vec3 v = dir.scale(0.6 + random.nextDouble() * 0.7).add(own)
                    .add(random.nextGaussian() * 0.07, random.nextGaussian() * 0.07, random.nextGaussian() * 0.07);
            Vec3 p = mouth.add(dir.scale(random.nextDouble() * 0.6));
            level().addParticle(i % 7 == 0 ? ParticleTypes.LARGE_SMOKE : i % 9 == 0 ? ParticleTypes.LAVA
                    : ParticleTypes.FLAME, p.x, p.y, p.z, v.x, v.y, v.z);
        }
        if (tickCount % 4 == 0) {
            level().playLocalSound(mouth.x, mouth.y, mouth.z, SoundEvents.BLAZE_SHOOT, SoundSource.NEUTRAL,
                    1f, 0.5f + random.nextFloat() * 0.2f, false);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            anim.tick(this);
            if (isBreathing()) breathEffects();
        } else {
            if (actionCooldown > 0) actionCooldown--;
            serverFire();
            if (isVehicle()) resetFallDistance();
        }
    }

    // ---------- varios ----------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Fuel", entityData.get(FUEL));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Fuel")) entityData.set(FUEL, tag.getInt("Fuel"));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() != null && source.getEntity() == getControllingPassenger()) return false;
        return super.hurt(source, amount);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(6); // el modelo es mucho mayor que la caja de colisión
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENDER_DRAGON_AMBIENT;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENDER_DRAGON_HURT;
    }

    @Override
    public float getVoicePitch() {
        return 1.3f + random.nextFloat() * 0.15f;
    }

    @Override
    protected float getSoundVolume() {
        return 0.6f;
    }
}
