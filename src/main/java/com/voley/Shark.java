package com.voley;

import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Tiburón peregrino: se domestica con pepinos de mar, lleva a dos jinetes (conduce el dueño) y, nadando por el
 * océano, va filtrando cosas que guarda en la boca.
 */
public class Shark extends WaterAnimal implements HasCustomInventoryScreen {
    private static final EntityDataAccessor<java.util.Optional<UUID>> OWNER =
            SynchedEntityData.defineId(Shark.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> FEEDING =
            SynchedEntityData.defineId(Shark.class, EntityDataSerializers.BOOLEAN);
    public static final int PICKLES_NEEDED = 8;
    public static final int MOUTH_SIZE = 27;
    private static final double SEAT_HEIGHT = 1.85;
    private static final double[] SEATS = {1.55, 0.65};

    /** Lo que lleva en la boca. */
    public final SimpleContainer mouth = new SimpleContainer(MOUTH_SIZE);
    private int fed;
    private boolean sitting;
    private int nextCatch = 400;
    private int moving;
    private Vec3 lastPos;

    // Animación (cliente).
    private float phase, oPhase, sway, oSway, gape, oGape, pitch, oPitch;

    public Shark(EntityType<? extends Shark> type, Level level) {
        super(type, level);
        moveControl = new SmoothSwimmingMoveControl(this, 85, 5, 0.06f, 0.1f, false);
        lookControl = new SmoothSwimmingLookControl(this, 10);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.MOVEMENT_SPEED, 1.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, java.util.Optional.empty());
        builder.define(FEEDING, false);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FollowOwnerGoal());
        goalSelector.addGoal(4, new RandomSwimmingGoal(this, 0.7, 30) {
            @Override
            public boolean canUse() {
                return !sitting && !isVehicle() && super.canUse();
            }
        });
    }

    public UUID owner() {
        return entityData.get(OWNER).orElse(null);
    }

    public boolean isTamed() {
        return owner() != null;
    }

    public void tame(UUID who) {
        entityData.set(OWNER, java.util.Optional.ofNullable(who));
    }

    public boolean isSitting() {
        return sitting;
    }

    public boolean isFeeding() {
        return entityData.get(FEEDING);
    }

    // ---------- Doma y montura ----------

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isTamed()) {
            if (!stack.is(Items.SEA_PICKLE)) return super.mobInteract(player, hand);
            if (!level().isClientSide) {
                int give = Math.min(stack.getCount(), PICKLES_NEEDED - fed);
                stack.consume(give, player);
                fed += give;
                playSound(SoundEvents.DOLPHIN_EAT, 1, 0.6f);
                if (fed >= PICKLES_NEEDED) {
                    tame(player.getUUID());
                    level().broadcastEntityEvent(this, (byte) 7);
                    player.displayClientMessage(Component.translatable("entity.voley.basking_shark.tamed"), true);
                } else {
                    player.displayClientMessage(
                            Component.translatable("entity.voley.basking_shark.fed", fed, PICKLES_NEEDED), true);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        boolean mine = player.getUUID().equals(owner());
        if (stack.is(Items.STICK) && mine) {
            if (!level().isClientSide) {
                sitting = !sitting;
                getNavigation().stop();
                player.displayClientMessage(
                        Component.translatable("entity.voley.basking_shark." + (sitting ? "sit" : "follow")), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!stack.isEmpty()) return InteractionResult.PASS;
        if (player.isSecondaryUseActive()) {
            if (!mine) return InteractionResult.PASS;
            if (!level().isClientSide) openCustomInventoryScreen(player);
        } else if (!level().isClientSide && canAddPassenger(player) && (mine || isVehicle())) {
            player.startRiding(this);
            if (mine) player.displayClientMessage(Component.translatable("entity.voley.basking_shark.ride"), true);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Abre la boca: con clic agachado o con la tecla de inventario montado. Solo el dueño. */
    @Override
    public void openCustomInventoryScreen(Player player) {
        if (level().isClientSide || !player.getUUID().equals(owner())) return;
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new SharkMouthMenu(id, inventory, this), getDisplayName()));
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event != 7) {
            super.handleEntityEvent(event);
            return;
        }
        for (int i = 0; i < 20; i++) {
            level().addParticle(net.minecraft.core.particles.ParticleTypes.HEART, getRandomX(1), getRandomY() + 1,
                    getRandomZ(1), 0, 0.05, 0);
        }
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && getPassengers().size() < 2;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player && player.getUUID().equals(owner()) ? player : null;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        int seat = Math.max(0, getPassengers().indexOf(passenger));
        return new Vec3(0, SEAT_HEIGHT, SEATS[Math.min(seat, 1)]).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    protected void tickRidden(Player rider, Vec3 travel) {
        super.tickRidden(rider, travel);
        float turn = Mth.clamp(Mth.wrapDegrees(rider.getYRot() - getYRot()) * 0.15f, -4f, 4f);
        setYRot(getYRot() + turn);
        yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 travel) {
        float forward = rider.zza < 0 ? rider.zza * 0.4f : rider.zza;
        // Mirando casi al frente mantiene la profundidad.
        float look = rider.getXRot();
        float dive = Math.abs(look) < 15 ? 0 : -Mth.sin(look * Mth.DEG_TO_RAD) * Math.max(0, forward);
        return new Vec3(rider.xxa * 0.3f, dive, forward);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        return isInWater() ? 0.05f : 0;
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance() && isInWater()) {
            moveRelative(getSpeed(), input);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
        } else {
            super.travel(input);
        }
    }

    // ---------- Boca ----------

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            animate();
            return;
        }
        for (Entity rider : getPassengers()) rider.setAirSupply(rider.getMaxAirSupply());
        // Con jinete la posición la manda el cliente: se mira cuánto se ha movido, no la velocidad.
        if (lastPos != null && position().distanceToSqr(lastPos) > 0.02 * 0.02) moving = 20;
        else if (moving > 0) moving--;
        lastPos = position();
        boolean room = hasRoom();
        entityData.set(FEEDING, isInWater() && moving > 0 && room);
        if (!isTamed() || !isFeeding() || !level().getBiome(blockPosition()).is(BiomeTags.IS_OCEAN)) return;
        if (tickCount % 5 == 0) swallow();
        if (--nextCatch <= 0) {
            nextCatch = 400 + random.nextInt(401);
            catchSomething();
        }
    }

    public boolean hasRoom() {
        for (int i = 0; i < mouth.getContainerSize(); i++) {
            if (mouth.getItem(i).isEmpty()) return true;
        }
        return false;
    }

    /** Traga los objetos sueltos que tenga delante. */
    private void swallow() {
        Vec3 ahead = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(3));
        AABB reach = new AABB(ahead, ahead).inflate(1.6, 0, 1.6).expandTowards(0, 2, 0).expandTowards(0, -0.5, 0);
        for (ItemEntity item : level().getEntitiesOfClass(ItemEntity.class, reach, e -> e.isAlive() && !e.hasPickUpDelay())) {
            ItemStack rest = mouth.addItem(item.getItem().copy());
            if (rest.getCount() == item.getItem().getCount()) continue;
            if (rest.isEmpty()) item.discard();
            else item.setItem(rest);
            playSound(SoundEvents.ITEM_PICKUP, 0.6f, 0.5f);
        }
    }

    /** Un hallazgo del mar: casi siempre cosas corrientes, de vez en cuando algo bueno. */
    public void catchSomething() {
        int roll = random.nextInt(100);
        ItemStack found;
        if (roll < 22) found = new ItemStack(Items.COD, 1 + random.nextInt(3));
        else if (roll < 38) found = new ItemStack(Items.SALMON, 1 + random.nextInt(2));
        else if (roll < 44) found = new ItemStack(Items.TROPICAL_FISH);
        else if (roll < 49) found = new ItemStack(Items.PUFFERFISH);
        else if (roll < 66) found = new ItemStack(Items.KELP, 1 + random.nextInt(4));
        else if (roll < 74) found = new ItemStack(Items.SEAGRASS, 1 + random.nextInt(3));
        else if (roll < 83) found = new ItemStack(Items.INK_SAC, 1 + random.nextInt(2));
        else if (roll < 86) found = new ItemStack(Items.GLOW_INK_SAC);
        else if (roll < 92) found = new ItemStack(Items.PRISMARINE_SHARD, 1 + random.nextInt(2));
        else if (roll < 95) found = new ItemStack(Items.PRISMARINE_CRYSTALS);
        else if (roll < 97) found = new ItemStack(Items.NAUTILUS_SHELL);
        else if (roll < 99) found = new ItemStack(Items.NAME_TAG);
        else found = new ItemStack(Items.SADDLE);
        mouth.addItem(found);
        playSound(SoundEvents.GENERIC_SPLASH, 0.5f, 0.7f);
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        for (ItemStack stack : mouth.removeAllItems()) spawnAtLocation(stack);
    }

    // ---------- Animación ----------

    private void animate() {
        oPhase = phase;
        oSway = sway;
        oGape = gape;
        oPitch = pitch;
        double dx = getX() - xo, dy = getY() - yo, dz = getZ() - zo;
        float speed = (float) Math.sqrt(dx * dx + dz * dz);
        boolean water = isInWater();
        phase += water ? 0.09f + speed * 0.55f : 0.03f;
        sway += ((water ? Mth.clamp(0.45f + speed * 2, 0, 1) : 0.12f) - sway) * 0.08f;
        gape += ((isFeeding() ? 1 : 0) - gape) * 0.06f;
        float tilt = water ? Mth.clamp((float) (-Mth.atan2(dy, speed + 0.08) * Mth.RAD_TO_DEG), -35, 35) : 0;
        pitch += (tilt - pitch) * 0.1f;
    }

    public float phase(float partial) {
        return Mth.lerp(partial, oPhase, phase);
    }

    public float sway(float partial) {
        return Mth.lerp(partial, oSway, sway);
    }

    public float gape(float partial) {
        return Mth.lerp(partial, oGape, gape);
    }

    public float pitch(float partial) {
        return Mth.lerp(partial, oPitch, pitch);
    }

    /** Es mucho más largo que su caja: sin esto desaparecería al mirarle solo la cola. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(4, 2, 4);
    }

    // ---------- Varios ----------

    /** Varado en tierra no sufre. */
    @Override
    protected void handleAirSupply(int air) {
        setAirSupply(getMaxAirSupply());
    }

    @Override
    public boolean removeWhenFarAway(double distanceSqr) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.DOLPHIN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.DOLPHIN_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.5f;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner() != null) tag.putUUID("Owner", owner());
        tag.putInt("Fed", fed);
        tag.putBoolean("Sitting", sitting);
        tag.put("Mouth", mouth.createTag(registryAccess()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) tame(tag.getUUID("Owner"));
        fed = tag.getInt("Fed");
        sitting = tag.getBoolean("Sitting");
        mouth.fromTag(tag.getList("Mouth", 10), registryAccess());
    }

    /** Sigue al dueño si este va nadando o en barca. */
    private final class FollowOwnerGoal extends Goal {
        private Player target;

        private FollowOwnerGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!isTamed() || sitting || isVehicle() || !(level() instanceof ServerLevel server)) return false;
            target = server.getPlayerByUUID(owner());
            return target != null && !target.isSpectator() && (target.isInWater() || target.getVehicle() instanceof Boat)
                    && distanceToSqr(target) > 8 * 8 && distanceToSqr(target) < 48 * 48;
        }

        @Override
        public boolean canContinueToUse() {
            return !sitting && !isVehicle() && target.isAlive() && distanceToSqr(target) > 6 * 6
                    && distanceToSqr(target) < 48 * 48 && (target.isInWater() || target.getVehicle() instanceof Boat);
        }

        @Override
        public void tick() {
            if (tickCount % 10 == 0) getNavigation().moveTo(target, 1.2);
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }
}
