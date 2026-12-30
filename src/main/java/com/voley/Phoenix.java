package com.voley;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Ave fénix: enorme, inmune al fuego, deja un rastro de llamas al volar y no huye de nadie. Cuando muere arde hasta
 * quedar en cenizas (soltando plumas) y a los {@link #ASH_TICKS} ticks renace; solo muere de verdad si las cenizas se
 * mojan (o con /kill). Si le golpean se enfada: vuela alrededor y escupe {@link PhoenixFire}.
 *
 * <p>Se domestica con polvo de blaze y entonces se monta. Montado, el vuelo lo calcula el cliente del jinete.
 */
public class Phoenix extends FlyingBird implements TiltedMount {
    private static final EntityDataAccessor<java.util.Optional<java.util.UUID>> MASTER =
            SynchedEntityData.defineId(Phoenix.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final byte SHAKE_EVENT = 90;
    public static final int SHAKE_TICKS = 20;
    /** Ticks que quedan de sacudida (servidor: para bajar al otro; cliente: para la animación). */
    private int shaking;
    /** Aspecto ({@link PegasusGenes#SKIN_FIRE}, {@link PegasusGenes#SKIN_SOUL}, {@link PegasusGenes#SKIN_FROST},
     * {@link PegasusGenes#SKIN_VOID}): solo con el editor de genes. */
    private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(Phoenix.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ASHES = SynchedEntityData.defineId(Phoenix.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ANGRY = SynchedEntityData.defineId(Phoenix.class, EntityDataSerializers.BOOLEAN);
    /** Hacia dónde echa la llamarada: a nadie, hacia donde mira su jinete o a una entidad (su id). */
    private static final EntityDataAccessor<Integer> BREATH = SynchedEntityData.defineId(Phoenix.class, EntityDataSerializers.INT);
    private static final int NO_BREATH = -1;
    private static final int RIDER_BREATH = -2;
    /** Ticks que sigue enfadado después del último golpe. */
    private static final int ANGER_TICKS = 600;
    private static final int SPIT_EVERY = 40;
    private static final Flight FLIGHT = new Flight(0.55, 4f, 8f, 4.5, 100, 700, 0.25, 0.2, 8f, 40f);
    public static final int ASH_TICKS = 200;
    /** Polvo de blaze necesario para domesticarlo. */
    public static final int BLAZE_NEEDED = 8;
    /** Altura del asiento sobre el lomo y cuánto va por delante del centro. */
    private static final double SEAT_HEIGHT = 2.25;
    private static final double SEAT_FORWARD = 0.3;
    private static final float CENTER = 1.8f;
    /** Cuánto va el segundo jinete por detrás del primero. */
    private static final double SECOND_SEAT = 0.95;
    /** Boca respecto a los pies (la altura y lo que se adelanta), posado y en vuelo. Las usa el servidor. */
    private static final double MOUTH_UP = 3.55, MOUTH_AHEAD = 2.7, AIR_MOUTH_UP = 2.35, AIR_MOUTH_AHEAD = 3.4;
    /** Boca real, medida por el cliente al dibujar el modelo (respecto a los pies). */
    public Vec3 mouthOffset;
    public int mouthSeen = -100;
    // Vuelo montado: velocidades en bloques por tick.
    public static final double CRUISE_SPEED = 1.0;
    public static final double BOOST_SPEED = 1.85;
    public static final double DIVE_SPEED = 2.4;

    private int ashTime;
    private int fed;
    private int calmFed;
    // Enfado (servidor).
    private LivingEntity angryAt;
    private int anger;
    private int spitCooldown;
    private double orbit;
    /** Sigue agachado desde que iba en el aire: aún no cuenta para bajarse. */
    private boolean sneakLatch;
    // Fuego del jinete (servidor).
    private int breathTicks;

    // Vuelo montado (cliente del jinete).
    private boolean riddenFlying;
    private double flightSpeed;
    private float flightYaw;
    private float flightPitch;
    private float yawVelocity;
    private float pitchVelocity;
    private float strafeLean;
    private int flyAge;
    private boolean jumpHeld;

    // Animación (cliente).
    private float spread, oSpread, sweep, oSweep, rush, oRush, tailYaw, oTailYaw, tailPitch, oTailPitch;
    private float lastFlap;
    private boolean wasAirborne;

    public Phoenix(EntityType<? extends Phoenix> type, Level level) {
        super(type, level);
        // Las alas sobresalen mucho de la caja: no se recorta por encuadre.
        noCulling = true;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.STEP_HEIGHT, 1.1);
    }

    public int skin() {
        return entityData.get(SKIN);
    }

    public void setSkin(int skin) {
        entityData.set(SKIN, Mth.clamp(skin, 0, PegasusGenes.PHOENIX_SKINS - 1));
    }

    /** Las llamas de un aspecto especial son de su color: azules o almas. */
    private ParticleOptions tinted(ParticleOptions particle) {
        if (skin() == PegasusGenes.SKIN_NONE || (particle != ParticleTypes.FLAME && particle != ParticleTypes.LAVA)) return particle;
        boolean flame = particle == ParticleTypes.FLAME;
        return switch (skin()) {
            case PegasusGenes.SKIN_FIRE -> ParticleTypes.SOUL_FIRE_FLAME;
            case PegasusGenes.SKIN_FROST -> flame ? ParticleTypes.SNOWFLAKE : ParticleTypes.ITEM_SNOWBALL;
            case PegasusGenes.SKIN_VOID -> flame ? ParticleTypes.DRAGON_BREATH : ParticleTypes.PORTAL;
            default -> ParticleTypes.SCULK_SOUL;
        };
    }

    public boolean inAshes() {
        return entityData.get(ASHES);
    }

    /** Polvo de blaze que lleva comido mientras es salvaje. */
    public int fed() {
        return fed;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MASTER, java.util.Optional.empty());
        builder.define(SKIN, PegasusGenes.SKIN_NONE);
        builder.define(ASHES, false);
        builder.define(ANGRY, false);
        builder.define(BREATH, NO_BREATH);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Skin", skin());
        if (inAshes()) tag.putInt("Ashes", ashTime);
        tag.putInt("Blaze", fed);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setSkin(tag.getInt("Skin"));
        entityData.set(ASHES, tag.contains("Ashes"));
        ashTime = tag.getInt("Ashes");
        fed = tag.getInt("Blaze");
    }

    // ---------- Vuelo libre ----------

    @Override
    protected Flight flight() {
        return FLIGHT;
    }

    @Override
    protected int nextRest() {
        return 160 + random.nextInt(240);
    }

    @Override
    protected void registerGoals() {
        addGroundGoals(0.7);
    }

    /** Vuelta muy amplia con subidas y bajadas, y a posarse. */
    @Override
    public void takeOff() {
        if (inAshes() || isVehicle()) return;
        Vec3 from = position();
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        int turn = random.nextBoolean() ? 1 : -1;
        double radius = 14 + random.nextDouble() * 8;
        Vec3 center = from.add(new Vec3(-ahead.z, 0, ahead.x).scale(turn * radius)).add(ahead.scale(5));
        double ground = loaded(center.x, center.z) ? surface(center.x, center.z) : from.y;
        double top = Math.max(from.y, ground + 14 + random.nextDouble() * 8);
        double angle = Math.atan2(from.z - center.z, from.x - center.x);
        List<Vec3> points = new ArrayList<>();
        Vec3 last = from;
        for (int i = 1, n = 10 + random.nextInt(8); i <= n; i++) {
            angle += turn * Math.PI / 4;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            if (!loaded(x, z)) continue;
            Vec3 point = new Vec3(x, Math.min(top, from.y + i * 3) + Math.sin(i * 1.2) * 2, z);
            if (!roomy(last, point)) continue;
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
    public boolean airborne() {
        // El jinete manda: su cliente sabe si vuela antes que el servidor.
        if (level().isClientSide && isVehicle() && isControlledByLocalInstance()) return riddenFlying;
        return super.airborne();
    }

    private double movedSpeed() {
        double dx = getX() - xo;
        double dy = getY() - yo;
        double dz = getZ() - zo;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    @Override
    protected float flapAmplitude(double dy) {
        double speed = movedSpeed();
        if (state() == LANDING) return 1.1f;
        if (dy < -0.45) return 0.05f;          // en picado, alas quietas y recogidas
        if (speed > 1.3) return 0.22f;         // lanzado: apenas las bate
        if (speed < 0.3 || dy > 0.08) return 1.1f;
        return (tickCount + getId() * 7) % 80 < 50 ? 0.95f : 0.1f;
    }

    @Override
    protected float flapSpeed(double dy) {
        double speed = movedSpeed();
        if (speed > 1.3) return 0.4f;
        if (state() == LANDING || speed < 0.3 || dy > 0.08) return 0.34f;
        return 0.24f;
    }

    @Override
    protected float bankTarget(float yawDelta) {
        return Mth.clamp(yawDelta * 8f - strafeLean * 22f, -42f, 42f);
    }

    @Override
    protected float climbTarget(double flat, double dy) {
        return Mth.clamp((float) Math.toDegrees(Math.atan2(dy, Math.max(flat, 0.5))), -60f, 48f);
    }

    @Override
    protected void flapNoise(boolean braking, double up) {
        if (airTime % (braking ? 16 : 26) == 1) playSound(Voley.PHOENIX_FLAP, 1.2f, 0.65f + random.nextFloat() * 0.15f);
    }

    /** Tan grande se ve de lejos: el juego la dejaría de dibujar antes que de enviarla. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double range = 220 * getViewScale();
        return distance < range * range;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(6, 2.5, 6);
    }

    @Override
    protected boolean canLook() {
        return !inAshes();
    }

    // ---------- No se posa en nadie ----------

    @Override
    protected void tryPerch(Player player) {
    }

    @Override
    public Vec3 perchPoint(Player host, float partial) {
        return host.getPosition(partial);
    }

    // ---------- Doma y montura ----------

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (inAshes()) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.BLAZE_POWDER)) return feed(player, stack);
        if (isTamed() && hand == InteractionHand.MAIN_HAND && stack.isEmpty()) {
            // Con alguien montado, cualquier otro jugador puede subirse detrás.
            if (isVehicle() && !hasPassenger(player) && !player.isShiftKeyDown()) {
                if (!level().isClientSide && getPassengers().size() < 2 && !isAngry()) player.startRiding(this);
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            if (!level().isClientSide && player.getUUID().equals(owner)) {
                if (player.isShiftKeyDown()) {
                    sitting = !sitting;
                    getNavigation().stop();
                    player.displayClientMessage(
                            Component.translatable(getType().getDescriptionId() + (sitting ? ".sit" : ".follow")), true);
                } else if (!isVehicle() && !isAngry()) {
                    mount(player);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return InteractionResult.PASS;
    }

    private InteractionResult feed(Player player, ItemStack stack) {
        if (isAngry()) return InteractionResult.PASS;
        if (!isTamed()) {
            if (airborne()) return InteractionResult.PASS;
            if (!level().isClientSide) {
                int give = Math.min(stack.getCount(), BLAZE_NEEDED - fed);
                stack.consume(give, player);
                fed += give;
                // Mientras le dan de comer no se va.
                calmFed = 400;
                getNavigation().stop();
                playSound(Voley.PHOENIX_AMBIENT, 1f, 1.2f);
                hearts(ParticleTypes.FLAME, 25);
                if (fed >= BLAZE_NEEDED) {
                    tame(player.getUUID());
                    setHealth(getMaxHealth());
                    hearts(ParticleTypes.HEART, 12);
                    playSound(Voley.PHOENIX_REBIRTH, 1.2f, 1f);
                    player.displayClientMessage(Component.translatable("entity.voley.phoenix.tamed"), true);
                } else {
                    player.displayClientMessage(Component.translatable("entity.voley.phoenix.fed", fed, BLAZE_NEEDED), true);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (getHealth() >= getMaxHealth()) return InteractionResult.PASS;
        if (!level().isClientSide) {
            stack.consume(1, player);
            heal(8);
            hearts(ParticleTypes.FLAME, 20);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void hearts(ParticleOptions particle, int count) {
        ((ServerLevel) level()).sendParticles(tinted(particle), getX(), getY() + 2.2, getZ(), count, 0.9, 0.7, 0.9, 0.02);
    }

    private void mount(Player player) {
        sitting = false;
        calmFed = 0;
        getNavigation().stop();
        if (airborne()) setDown();
        player.setYRot(getYRot());
        if (player.startRiding(this)) {
            player.displayClientMessage(Component.translatable("entity.voley.phoenix.ride",
                    Component.keybind("key.voley.phoenix_fire")), true);
        }
    }

    @Override
    public LivingEntity getControllingPassenger() {
        // Solo conduce su dueño: el segundo jinete nunca, aunque se quede solo encima.
        return getFirstPassenger() instanceof Player player && isTamed() && !inAshes() && isMaster(player) ? player : null;
    }

    public boolean isMaster(Entity entity) {
        return entityData.get(MASTER).map(entity.getUUID()::equals).orElse(false);
    }

    public int shaking() {
        return shaking;
    }

    /** Sin su dueño encima, se sacude y baja a quien quede. */
    private void shakeOff() {
        boolean stranger = isVehicle() && getPassengers().stream().noneMatch(this::isMaster);
        if (shaking == 0) {
            if (!stranger) return;
            shaking = SHAKE_TICKS;
            level().broadcastEntityEvent(this, SHAKE_EVENT);
            playSound(Voley.PHOENIX_AMBIENT, 1f, 0.8f);
        }
        shaking--;
        if (shaking == SHAKE_TICKS / 2 && stranger) {
            for (Entity rider : java.util.List.copyOf(getPassengers())) {
                if (airborne() && rider instanceof LivingEntity living) {
                    living.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 200));
                }
                rider.stopRiding();
            }
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SHAKE_EVENT) shaking = SHAKE_TICKS;
        else super.handleEntityEvent(id);
    }

    /** Mientras sea cierto, agacharse baja en vez de desmontar. */
    public boolean holdsRider() {
        return airborne() || sneakLatch;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && getPassengers().size() < 2;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        boolean behind = getPassengers().indexOf(passenger) > 0;
        double up = behind && !airborne() ? SEAT_HEIGHT - 0.25 : SEAT_HEIGHT;
        return new Vec3(0, up, behind ? SEAT_FORWARD - SECOND_SEAT : SEAT_FORWARD).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    public boolean isNoGravity() {
        return super.isNoGravity() || (isVehicle() && airborne());
    }

    @Override
    public float tilt(float partialTick) {
        return climb(partialTick);
    }

    @Override
    public float pivot() {
        return CENTER;
    }

    // ---------- Vuelo montado ----------

    @Override
    public void travel(Vec3 input) {
        if (getControllingPassenger() instanceof Player rider) {
            if (isControlledByLocalInstance()) ride(rider, input);
            return;
        }
        super.travel(input);
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 travelVector) {
        return new Vec3(rider.xxa * 0.6f, 0, rider.zza < 0 ? rider.zza * 0.5f : rider.zza);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        float speed = (float) getAttributeValue(Attributes.MOVEMENT_SPEED);
        return PhoenixControls.read.apply(rider).boost() ? speed * 1.6f : speed;
    }

    private void ride(Player rider, Vec3 input) {
        PhoenixControls.Keys keys = PhoenixControls.read.apply(rider);
        if (riddenFlying) {
            riddenFlight(rider, keys);
        } else {
            strafeLean = 0;
            setYRot(Mth.approachDegrees(getYRot(), rider.getYRot(), 9f));
            setXRot(0);
            yBodyRot = getYRot();
            yHeadRot = yBodyRot;
            super.travel(input);
            if (keys.jump() && !jumpHeld && (onGround() || isInWater())) {
                launch(rider);
            } else if (!onGround() && !isInWater() && getDeltaMovement().y < -0.6) {
                // Se ha tirado por un borde: abre las alas.
                startRiddenFlight(rider, getDeltaMovement().horizontalDistance());
            }
        }
        jumpHeld = keys.jump();
    }

    private void startRiddenFlight(Player rider, double speed) {
        riddenFlying = true;
        flyAge = 0;
        flightSpeed = speed;
        flightYaw = getYRot();
        flightPitch = 0;
        yawVelocity = 0;
        pitchVelocity = 0;
    }

    /** Despegue: un salto fuerte con un golpe de alas. */
    private void launch(Player rider) {
        startRiddenFlight(rider, 0.3);
        setOnGround(false);
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot()).scale(0.3);
        setDeltaMovement(ahead.x, 0.95, ahead.z);
        move(MoverType.SELF, getDeltaMovement());
    }

    private void riddenFlight(Player rider, PhoenixControls.Keys keys) {
        flyAge++;
        float forward = keys.forward();
        boolean boost = keys.boost() && forward >= 0;
        // El rumbo persigue la mirada con inercia: entra y sale de las curvas con suavidad.
        float rate = boost ? 4.5f : 6.5f;
        float turn = Mth.wrapDegrees(rider.getYRot() - flightYaw);
        yawVelocity += (Mth.clamp(turn * 0.22f, -rate, rate) - yawVelocity) * 0.3f;
        flightYaw += yawVelocity;
        boolean moving = forward > 0 || boost || flightSpeed > 0.5;
        float aim = Mth.clamp(rider.getXRot(), -75f, 80f) * (moving ? 1f : 0.25f);
        pitchVelocity += (Mth.clamp((aim - flightPitch) * 0.2f, -5f, 5f) - pitchVelocity) * 0.3f;
        flightPitch += pitchVelocity;

        double target = boost ? BOOST_SPEED : forward > 0 ? CRUISE_SPEED : 0;
        if (flightSpeed < target) {
            flightSpeed = Math.min(target, flightSpeed + (boost ? 0.07 : 0.035));
        } else {
            // Sin teclas planea un buen rato; con S frena.
            double drag = forward < 0 ? 0.08 : 0.01 + (flightSpeed - target) * 0.01;
            flightSpeed = Math.max(target, flightSpeed - drag);
        }
        // La gravedad: picar acelera y trepar cuesta.
        if (flightSpeed > 0.15) flightSpeed += Mth.sin(flightPitch * Mth.DEG_TO_RAD) * 0.055;
        flightSpeed = Mth.clamp(flightSpeed, forward > 0 ? 0.45 : 0, DIVE_SPEED);

        double lift = keys.jump() ? 0.55 : keys.descend() ? -0.65 : 0;
        if (flyAge < 12) lift = Math.max(lift, 0.6 * (1 - flyAge / 12.0));
        if (lift == 0 && flightSpeed < 0.15) lift = Mth.sin(tickCount * 0.14f) * 0.035;
        Vec3 wanted = Vec3.directionFromRotation(flightPitch, flightYaw).scale(flightSpeed)
                .add(right(flightYaw).scale(-keys.strafe() * 0.45))
                .add(0, lift, 0);
        Vec3 motion = getDeltaMovement().lerp(wanted, 0.22);
        if (isInWater()) motion = new Vec3(motion.x, Math.max(motion.y, 0.4), motion.z);
        strafeLean += (keys.strafe() - strafeLean) * 0.25f;

        setYRot(flightYaw);
        setXRot(flightPitch * 0.5f);
        yBodyRot = flightYaw;
        yHeadRot = flightYaw;
        setDeltaMovement(motion);
        move(MoverType.SELF, motion);
        if (horizontalCollision) flightSpeed *= 0.7;
        walkAnimation.update(0f, 0.4f);

        boolean settle = keys.descend() || flightPitch > 8 || motion.horizontalDistance() < 0.5;
        if (flyAge > 10 && onGround() && !keys.jump() && settle) {
            riddenFlying = false;
            flightSpeed = 0;
            strafeLean = 0;
            setDeltaMovement(motion.x * 0.4, 0, motion.z * 0.4);
        }
    }

    /** En el servidor, con jinete: solo hay que saber si va por el aire. */
    private void riddenTick(Player rider) {
        boolean air = level().noCollision(this, getBoundingBox().move(0, -0.6, 0)) && !isInWater();
        if (!air) {
            setState(GROUND);
        } else if (!airborne()) {
            setState(FLYING);
        }
        if (!rider.isShiftKeyDown()) {
            sneakLatch = false;
        } else if (air) {
            sneakLatch = true;
        }
        fallDistance = 0;
        for (Entity passenger : getPassengers()) passenger.resetFallDistance();
    }

    /** El jinete pide fuego: mientras siga pidiéndolo, el chorro no se corta. */
    public void breathe(Player rider) {
        if (getControllingPassenger() != rider) return;
        breathTicks = 5;
        entityData.set(BREATH, RIDER_BREATH);
    }

    /** ¿Está echando la llamarada? */
    public boolean breathing() {
        return entityData.get(BREATH) != NO_BREATH;
    }

    /** Boca y dirección del chorro (las calculan igual servidor y cliente); null si no está escupiendo. */
    private Vec3[] breath() {
        int at = entityData.get(BREATH);
        if (at == NO_BREATH) return null;
        if (at == RIDER_BREATH) {
            if (!(getFirstPassenger() instanceof Player rider)) return null;
            Vec3 mouth = mouth(getYRot());
            Vec3 aim = rider.pick(24, 1f, false).getLocation();
            if (aim.distanceTo(mouth) < 8) aim = rider.getEyePosition().add(rider.getLookAngle().scale(14));
            Vec3 way = aim.subtract(mouth).normalize();
            // Hacia atrás no: le atravesaría el cuerpo.
            float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90f;
            float pitch = (float) -(Math.asin(Mth.clamp(way.y, -1, 1)) * Mth.RAD_TO_DEG);
            yaw = getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - getYRot()), -60f, 60f);
            // Posado, no se la echa a los pies aunque la cámara mire hacia abajo.
            if (!airborne()) pitch = Math.min(pitch, 25f);
            return new Vec3[] {mouth, Vec3.directionFromRotation(pitch, yaw)};
        }
        Entity target = level().getEntity(at);
        if (target == null) return null;
        float yaw = (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * Mth.RAD_TO_DEG) - 90f;
        Vec3 mouth = mouth(yaw);
        return new Vec3[] {mouth, target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(mouth).normalize()};
    }

    /** Dónde está la boca mirando hacia {@code yaw}: la medida al dibujar o, sin ella, la calculada. */
    private Vec3 mouth(float yaw) {
        if (mouthOffset != null && level().isClientSide && tickCount - mouthSeen < 5) return position().add(mouthOffset);
        boolean air = airborne();
        double up = air ? AIR_MOUTH_UP : MOUTH_UP;
        double ahead = air ? AIR_MOUTH_AHEAD : MOUTH_AHEAD;
        // En vuelo el cuerpo entero cabecea alrededor de su centro.
        float pitch = air ? getXRot() * Mth.DEG_TO_RAD : 0;
        double high = up - CENTER;
        double forward = ahead * Mth.cos(pitch) + high * Mth.sin(pitch);
        double height = CENTER - ahead * Mth.sin(pitch) + high * Mth.cos(pitch);
        return position().add(Vec3.directionFromRotation(0, yaw).scale(forward)).add(0, height, 0);
    }

    /** En el servidor: quema, suena y apaga el chorro cuando se acaba. */
    private void breathTick() {
        if (breathTicks <= 0) return;
        breathTicks--;
        Vec3[] jet = breath();
        LivingEntity attacker = getControllingPassenger() instanceof Player rider ? rider : this;
        if (jet == null || inAshes() || breathTicks == 0) {
            breathTicks = 0;
            entityData.set(BREATH, NO_BREATH);
            return;
        }
        // Solo el fuego (naranja o azul) quema; los demás alientos dejan su propio efecto.
        boolean fire = skin() == PegasusGenes.SKIN_NONE || skin() == PegasusGenes.SKIN_FIRE;
        PhoenixFire.blast(this, attacker, jet[0], jet[1], PhoenixFire.RANGE, 3f, fire, switch (skin()) {
            case PegasusGenes.SKIN_SOUL -> PhoenixFire::wither;
            case PegasusGenes.SKIN_FROST -> PhoenixFire::freeze;
            case PegasusGenes.SKIN_VOID -> PhoenixFire::abyss;
            default -> PhoenixFire::ignite;
        });
        if (tickCount % 6 == 0) {
            SoundEvent roar = switch (skin()) {
                case PegasusGenes.SKIN_SOUL -> SoundEvents.SOUL_ESCAPE.value();
                case PegasusGenes.SKIN_FROST -> SoundEvents.PLAYER_HURT_FREEZE;
                case PegasusGenes.SKIN_VOID -> SoundEvents.ENDERMAN_TELEPORT;
                default -> SoundEvents.FIRECHARGE_USE;
            };
            playSound(roar, 1.3f, 0.6f + random.nextFloat() * 0.2f);
        }
    }

    /** En el cliente: las llamas salen del pico y avanzan con el ave. */
    private void breathFlames() {
        Vec3[] jet = breath();
        if (jet == null) return;
        Vec3 own = new Vec3(getX() - xo, getY() - yo, getZ() - zo);
        // La boca medida es la del dibujo: las llamas nacen ahí y luego avanzan con el ave.
        Vec3 from = mouthOffset != null && tickCount - mouthSeen < 5 ? new Vec3(xo, yo, zo).add(mouthOffset) : jet[0];
        for (int i = 0; i < 14; i++) {
            Vec3 way = jet[1].scale(0.6 + random.nextDouble() * 0.6)
                    .add(random.nextGaussian() * 0.07, random.nextGaussian() * 0.07, random.nextGaussian() * 0.07);
            Vec3 at = from.add(jet[1].scale(random.nextDouble() * 0.6));
            float size = 1.5f + random.nextFloat() * 2.5f;
            if (skin() == PegasusGenes.SKIN_NONE) PhoenixControls.flame.spawn(at, way.add(own), size);
            else PhoenixControls.jet.spawn(skin(), at, way.add(own), size);
        }
        if (random.nextInt(3) == 0) {
            Vec3 at = jet[0].add(jet[1].scale(2 + random.nextDouble() * 4));
            level().addParticle(skin() == PegasusGenes.SKIN_NONE && random.nextBoolean() ? ParticleTypes.LAVA : ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 0, 0.02, 0);
        }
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
        for (Entity passenger : getPassengers()) {
            if (passenger instanceof LivingEntity living) living.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200));
        }
        ejectPassengers();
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
        burst(ParticleTypes.FLAME, 200, 0.2);
        burst(ParticleTypes.LARGE_SMOKE, 60, 0.06);
    }

    private void reborn() {
        entityData.set(ASHES, false);
        setHealth(getMaxHealth());
        burst(ParticleTypes.FLAME, 260, 0.35);
        burst(ParticleTypes.LAVA, 40, 0.1);
        playSound(Voley.PHOENIX_REBIRTH, 2f, 1f);
        takeOff();
    }

    private void burst(ParticleOptions particle, int count, double speed) {
        ((ServerLevel) level()).sendParticles(tinted(particle), getX(), getY() + 1, getZ(), count, 0.8, 0.7, 0.8, speed);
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
        // Montado no se enfada, y a su dueño se lo perdona.
        if (attacker == this || isVehicle() || attacker.getUUID().equals(owner) || !canFight(attacker)) return;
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
        orbit += 0.04;
        Vec3 goal = angryAt.position().add(Math.cos(orbit) * 11, 5, Math.sin(orbit) * 11);
        double flat = Math.hypot(goal.x - getX(), goal.z - getZ());
        double up = steer(goal, goal.y - getY(), 10f, Mth.clamp(flat * 0.1, 0.15, 0.55), 0.3, 0.3);
        setState(FLYING);
        flapNoise(false, up);
        // La cabeza, hacia la presa.
        yHeadRot = (float) (Mth.atan2(angryAt.getZ() - getZ(), angryAt.getX() - getX()) * Mth.RAD_TO_DEG) - 90f;
        if (--spitCooldown <= 0 && distanceToSqr(angryAt) < PhoenixFire.RANGE * PhoenixFire.RANGE && hasLineOfSight(angryAt)) spit(angryAt);
    }

    private void spit(LivingEntity target) {
        spitCooldown = SPIT_EVERY;
        breathTicks = 18;
        entityData.set(BREATH, target.getId());
    }

    /** Las cenizas no se pueden golpear más, y su jinete no lo hiere (ni de rebote). */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return (inAshes() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))
                || (source.getEntity() != null && hasPassenger(source.getEntity()))
                || super.isInvulnerableTo(source);
    }

    @Override
    public boolean isPushable() {
        return !inAshes() && !isVehicle() && super.isPushable();
    }

    @Override
    protected boolean busy() {
        return inAshes() || isVehicle() || (isTamed() && sitting);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (inAshes()) {
            if (isInWater()) {
                // Mojadas no hay quien las encienda.
                playSound(SoundEvents.FIRE_EXTINGUISH, 1f, 1f);
                burst(ParticleTypes.LARGE_SMOKE, 60, 0.05);
                setHealth(0);
                die(damageSources().drown());
            } else if (--ashTime <= 0) {
                reborn();
            }
            return;
        }
        if (isVehicle()) return;
        if (calmFed > 0) calmFed--;
        if (angryAt != null) {
            if (--anger > 0 && canFight(angryAt) && distanceToSqr(angryAt) < 64 * 64) {
                fight();
                return;
            }
            calmDown();
        }
        if (airborne()) {
            fly();
            return;
        }
        boolean fell = isInWater() || (!onGround() && fallDistance > 1.5f);
        if (isTamed()) {
            // Manso: no se va de paseo; espera o sigue a su dueño.
            if (fell) {
                takeOff();
            } else if (!sitting) {
                follow();
            }
        } else if (fell || (calmFed == 0 && --rest <= 0)) {
            takeOff();
        }
    }

    // ---------- Cliente ----------

    @Override
    public void tick() {
        super.tick();
        if (!isVehicle()) {
            riddenFlying = false;
            strafeLean = 0;
            sneakLatch = false;
        }
        if (!level().isClientSide) {
            entityData.set(MASTER, java.util.Optional.ofNullable(owner));
            shakeOff();
            if (getControllingPassenger() instanceof Player rider) riddenTick(rider);
            breathTick();
            return;
        }
        if (shaking > 0) shaking--;
        animatePhoenix();
        particles();
        breathFlames();
    }

    private void animatePhoenix() {
        boolean air = airborne();
        double speed = movedSpeed();
        double dy = getY() - yo;
        // En el suelo, de vez en cuando abre las alas para lucirse.
        boolean display = !isNoAi() && !isVehicle() && !inAshes() && !sat() && (tickCount + getId() * 37) % 520 < 55 && tickCount > 100;
        oSpread = spread;
        spread += ((air ? 1f : display ? 0.9f : isAngry() ? 1f : 0f) - spread) * 0.18f;
        oRush = rush;
        rush += ((air ? Mth.clamp((float) (speed - 1.05) / 0.7f, 0, 1) : 0f) - rush) * 0.15f;
        oSweep = sweep;
        float fold = Mth.clamp((float) ((speed - 1.25) / 0.8 + Math.max(0, -dy - 0.3) * 1.4), 0, 1);
        sweep += ((air ? fold : 0f) - sweep) * 0.12f;
        oTailYaw = tailYaw;
        tailYaw += ((air ? Mth.clamp(-Mth.wrapDegrees(yBodyRot - yBodyRotO) * 0.08f, -0.5f, 0.5f) : 0f) - tailYaw) * 0.12f;
        oTailPitch = tailPitch;
        tailPitch += ((air ? Mth.clamp((float) -dy * 0.6f, -0.3f, 0.3f) : 0f) - tailPitch) * 0.12f;
        if (isVehicle()) {
            // Golpe de ala: en la bajada de cada batida.
            float flap = Mth.sin(flapPhase(1f));
            if (air && lastFlap > 0 && flap <= 0 && flapAmp(1f) > 0.5f) sound(Voley.PHOENIX_FLAP, 0.9f, 0.6f);
            lastFlap = flap;
            if (air && !wasAirborne) {
                sound(Voley.PHOENIX_FLAP, 1.4f, 0.5f);
                sound(SoundEvents.FIRECHARGE_USE, 0.8f, 0.7f);
                for (int i = 0; i < 60; i++) {
                    double a = i * Math.PI / 30;
                    flare(ParticleTypes.FLAME, new Vec3(getX() + Math.cos(a) * 1.5, getY() + 0.2, getZ() + Math.sin(a) * 1.5),
                            new Vec3(Math.cos(a) * 0.3, 0.02, Math.sin(a) * 0.3));
                }
            }
            if (rush > 0.5f && oRush <= 0.5f) sound(SoundEvents.BLAZE_SHOOT, 0.9f, 0.6f);
        }
        wasAirborne = air;
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playLocalSound(getX(), getY() + 1, getZ(), sound, SoundSource.NEUTRAL, volume, pitch + random.nextFloat() * 0.1f, false);
    }

    private void particles() {
        if (inAshes()) {
            if (random.nextInt(2) == 0) spark(ParticleTypes.SMOKE, 0, 0, 0.6, 1.2, 0.02);
            if (random.nextInt(5) == 0) spark(ParticleTypes.SMALL_FLAME, 0, 0, 0.5, 1.0, 0.01);
            return;
        }
        if (!airborne()) {
            if (random.nextInt(4) == 0) spark(ParticleTypes.SMALL_FLAME, -2.5, 0, 1.3, 1.6, 0.01);
            return;
        }
        // Estela desde la cola; lanzado, también desde las puntas de las alas.
        for (int i = 0; i < 3; i++) spark(ParticleTypes.SMALL_FLAME, -3.5 - random.nextDouble() * 2.5, 0, 1.6, 0.8, 0);
        if (random.nextInt(2) == 0) spark(ParticleTypes.FLAME, -5, 0, 1.6, 1.0, 0);
        float fast = rush(1f);
        if (fast > 0.3f) {
            for (int side = -1; side <= 1; side += 2) {
                spark(ParticleTypes.FLAME, -1.5, side * 4.2, 1.9, 0.3, 0);
                spark(ParticleTypes.SMALL_FLAME, -2.2, side * 4.6, 1.9, 0.4, 0);
            }
            if (random.nextInt(3) == 0) spark(ParticleTypes.LAVA, -3, 0, 1.6, 0.6, 0);
        }
    }

    /** Partícula en un punto relativo al ave: hacia delante, hacia su derecha y en altura. */
    private void spark(ParticleOptions particle, double ahead, double side, double height, double spread, double rise) {
        Vec3 forward = Vec3.directionFromRotation(0, yBodyRot);
        Vec3 at = position().add(forward.scale(ahead)).add(right(yBodyRot).scale(side)).add(0, height, 0);
        flare(particle, at.add((random.nextDouble() - 0.5) * spread, (random.nextDouble() - 0.5) * spread,
                (random.nextDouble() - 0.5) * spread), new Vec3(0, rise, 0));
    }

    /** Una chispa del cuerpo en el cliente, del color del aspecto. */
    private void flare(ParticleOptions particle, Vec3 at, Vec3 motion) {
        if (skin() != PegasusGenes.SKIN_NONE && particle != ParticleTypes.SMOKE) {
            PhoenixControls.jet.spawn(skin(), at, motion, particle == ParticleTypes.SMALL_FLAME ? 0.7f : 1.1f);
        } else {
            level().addParticle(particle, at.x, at.y, at.z, motion.x, motion.y, motion.z);
        }
    }

    public float spread(float partial) {
        return Mth.lerp(partial, oSpread, spread);
    }

    public float sweep(float partial) {
        return Mth.lerp(partial, oSweep, sweep);
    }

    /** Intensidad del acelerón (0 a 1), suavizada. */
    public float rush(float partial) {
        return Mth.lerp(partial, oRush, rush);
    }

    public float tailYaw(float partial) {
        return Mth.lerp(partial, oTailYaw, tailYaw);
    }

    public float tailPitch(float partial) {
        return Mth.lerp(partial, oTailPitch, tailPitch);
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
    protected float getSoundVolume() {
        return 1.8f;
    }

    @Override
    public float getVoicePitch() {
        return 0.75f + random.nextFloat() * 0.1f;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }
}
