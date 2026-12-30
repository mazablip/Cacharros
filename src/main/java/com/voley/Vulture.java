package com.voley;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Buitre: solitario. Camina despacio y encorvado; al echar a volar gana altura planeando en círculos amplios, con
 * batidas lentas, y después baja en espiral. Si ve a alguien con un cuarto de vida o menos, se lanza a por él.
 * La carne podrida tirada al suelo lo hace bajar; con {@link #MEAT_NEEDED} piezas de carne de la mano se domestica.
 * Manso, sigue a su dueño, se le sube al brazo y sale a por quien este golpee. Si el dueño cae desde muy alto,
 * lo agarra en el aire y lo devuelve al bloque del que cayó.
 */
public class Vulture extends FlyingBird {
    private static final Flight FLIGHT = new Flight(0.3, 5.5f, 12f, 3.0, 100, 1200, 0.14, 0.18, 12f, 35f);

    private static final float PREY_HEALTH = 0.25f;
    private static final EntityDataAccessor<Boolean> EATING = SynchedEntityData.defineId(Vulture.class, EntityDataSerializers.BOOLEAN);
    public static final int MEAT_NEEDED = 32;
    /** Sitio en el brazo (los hombros y la cabeza son de los cuervos). */
    public static final int ARM = 3;
    private static final int EAT_TICKS = 40;
    private static final float ARM_TURN = 35f;
    private static final EntityDataAccessor<Boolean> CARRYING = SynchedEntityData.defineId(Vulture.class, EntityDataSerializers.BOOLEAN);
    /** Distancia de las garras a los pies de quien cuelga de ellas. */
    private static final double GRIP = 1.95;
    private static final double CARRY_SPEED = 0.45;
    /** Ticks que se queda tranquilo en el suelo después de comer. */
    private static final int CALM_TICKS = 1200;

    // Comida y doma (servidor).
    private ItemEntity meat;
    private int meatTime;
    private int eating;
    private int calm;
    private int fed;
    // Encargo de su dueño (servidor).
    private boolean ordered;
    private boolean returning;
    private int returnTime;
    // Rescate (servidor).
    private ServerPlayer rescued;
    private Vec3 rescueSpot;
    private int rescueTicks;
    private double rescuedY;
    private boolean fromArm;

    // Caza (servidor).
    private LivingEntity prey;
    private int huntTime;
    private int huntCooldown;
    private int climbing;
    private Vec3 pullUp;

    public Vulture(EntityType<? extends Vulture> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 3);
    }

    @Override
    protected Item laidEgg() {
        return Voley.VULTURE_LAID_EGG;
    }

    @Override
    protected Flight flight() {
        return FLIGHT;
    }

    /** En las espirales basta con pasar por encima o por debajo: la altura se va ganando por el camino. */
    @Override
    protected boolean reached(Vec3 point) {
        return Math.hypot(point.x - getX(), point.z - getZ()) < FLIGHT.arrive();
    }

    @Override
    protected int nextRest() {
        return 200 + random.nextInt(300);
    }

    @Override
    protected void registerGoals() {
        addGroundGoals(0.7);
    }

    @Override
    protected float flapAmplitude(double dy) {
        if (carrying()) return 1f;
        // Aletea al despegar, al trepar deprisa y al frenar; el resto del tiempo planea.
        if (state() == LANDING || airTicksSeen < 50 || dy > 0.07) return 1.1f;
        return (tickCount + getId() * 7) % 180 < 34 ? 0.9f : 0f;
    }

    @Override
    protected float flapSpeed(double dy) {
        // Batidas amplias y lentas: una cada segundo y medio.
        return state() == LANDING ? 0.35f : 0.2f;
    }

    /** Ticks en el aire según el cliente (para aletear al despegar). */
    private int airTicksSeen;

    @Override
    public void tick() {
        if (level().isClientSide) airTicksSeen = airborne() ? airTicksSeen + 1 : 0;
        super.tick();
        // En el brazo mira hacia donde mira quien lo lleva (sin torcer demasiado el cuello).
        if (perched() && level().getEntity(perchedOn()) instanceof Player host) {
            yHeadRot = yBodyRot + Mth.clamp(Mth.wrapDegrees(host.yHeadRot - yBodyRot), -60f, 60f);
        }
    }

    /** Un golpe de ala por batida: al despegar, al trepar y al frenar. Planeando no suena. */
    @Override
    protected void flapNoise(boolean braking, double up) {
        if (airTime % (braking ? 18 : 31) == 1 && (braking || airTime < 50 || up > 0.07)) {
            playSound(Voley.VULTURE_FLAP, 0.6f, 0.9f + random.nextFloat() * 0.2f);
        }
    }

    @Override
    protected void leaveGround() {
        playSound(Voley.VULTURE_FLAP, 0.7f, 1f);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Voley.VULTURE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Voley.VULTURE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Voley.VULTURE_DEATH;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 260;
    }

    /** Las alas abiertas sobresalen mucho de la caja: que no desaparezcan al salir su centro de la pantalla. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(1.6, 0.4, 1.6);
    }

    /**
     * Sube en círculos hasta unos 18-24 bloques sobre el terreno y baja en espiral sobre el sitio elegido. Si tiene
     * otro buitre cerca, se va a volar lejos de él.
     */
    @Override
    public void takeOff() {
        // El manso no se va a dar vueltas: baja cerca.
        if (isTamed()) {
            takeOff(List.of(), null);
            return;
        }
        Vec3 from = position();
        Vec3 away = awayFromOthers();
        float yaw = away == null ? getYRot() * Mth.DEG_TO_RAD : (float) Mth.atan2(-away.x, away.z);
        Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        int turn = random.nextBoolean() ? 1 : -1;
        double radius = 8 + random.nextDouble() * 4;
        Vec3 side = new Vec3(-ahead.z, 0, ahead.x).scale(turn);
        Vec3 center = from.add(side.scale(radius)).add(ahead.scale(away == null ? 3 : 18));
        double ground = loaded(center.x, center.z) ? surface(center.x, center.z) : from.y;
        double top = Math.max(from.y, ground + 18 + random.nextDouble() * 6);
        double angle = Math.atan2(from.z - center.z, from.x - center.x);

        List<Vec3> points = new ArrayList<>();
        Vec3 last = from;
        for (int i = 1, n = 16 + random.nextInt(8); i <= n; i++) {
            angle += turn * Math.PI / 4;
            last = addIfClear(points, last, center, angle, radius, Math.min(top, from.y + i * 1.7));
        }
        Vec3 near = new Vec3(center.x, Math.min(from.y, ground) + 4, center.z);
        Vec3 perch = findPerch(near);
        for (int i = 0; i < 4 && perch != null && crowded(perch); i++) perch = findPerch(near);
        if (perch != null) {
            // Espiral de bajada, cada vez más cerrada.
            double high = last.y;
            for (int i = 1; i <= 14; i++) {
                angle += turn * Math.PI / 4;
                double t = i / 14.0;
                last = addIfClear(points, last, new Vec3(perch.x, 0, perch.z), angle, Mth.lerp(t, radius, 5),
                        Mth.lerp(t, high, perch.y + 3));
            }
        }
        takeOff(points, perch);
    }

    private Vec3 addIfClear(List<Vec3> points, Vec3 last, Vec3 center, double angle, double radius, double y) {
        double x = center.x + Math.cos(angle) * radius;
        double z = center.z + Math.sin(angle) * radius;
        if (!loaded(x, z)) return last;
        Vec3 point = new Vec3(x, y, z);
        if (!roomy(last, point)) return last;
        points.add(point);
        return point;
    }

    // ---------- Solitario ----------

    private List<Vulture> others(AABB area) {
        return level().getEntitiesOfClass(Vulture.class, area, v -> v != this && v.isAlive() && !v.airborne() && !v.perched() && !v.isTamed());
    }

    private boolean crowded(Vec3 spot) {
        return !others(new AABB(spot, spot).inflate(12)).isEmpty();
    }

    /** Dirección horizontal que aleja del buitre posado más cercano; null si está solo. */
    private Vec3 awayFromOthers() {
        Vulture other = others(getBoundingBox().inflate(14, 8, 14)).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (other == null) return null;
        Vec3 away = new Vec3(getX() - other.getX(), 0, getZ() - other.getZ());
        return away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize();
    }

    // ---------- Caza ----------

    /** Jugadores y mobs a los que les queda un cuarto de vida o menos. */
    public boolean isPrey(LivingEntity target) {
        if (target instanceof Vulture || !target.isAlive() || target.isInvulnerable()
                || target.getHealth() > target.getMaxHealth() * PREY_HEALTH) return false;
        if (target instanceof Player player) {
            return !player.isCreative() && !player.isSpectator() && level().getDifficulty() != Difficulty.PEACEFUL;
        }
        return target instanceof Mob;
    }

    private LivingEntity findPrey() {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(24, 32, 24), this::isPrey).stream()
                .filter(e -> clear(position(), e.position().add(0, e.getBbHeight() * 0.6, 0)))
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** Se lanza en picado, picotea, remonta unos bloques y vuelve a por la presa. */
    private void hunt() {
        huntTime++;
        boolean valid = ordered ? prey.isAlive() && prey.level() == level() : isPrey(prey);
        if (!valid || distanceToSqr(prey) > 48 * 48 || huntTime > 600) {
            // Si no consigue alcanzarla, la deja un rato.
            if (huntTime > 600) huntCooldown = 400;
            prey = null;
            if (ordered) {
                // Cumplido el encargo, vuelve al brazo.
                ordered = false;
                returning = true;
                returnTime = 0;
            } else {
                takeOff();
            }
            return;
        }
        airTime++;
        fallDistance = 0;
        Vec3 target = prey.position().add(0, prey.getBbHeight() * 0.5, 0);
        if (climbing > 0) {
            climbing--;
            target = pullUp;
        }
        double flat = Math.hypot(target.x - getX(), target.z - getZ());
        double up = steer(target, (target.y - getY() - 0.3) * 1.5, 12f, Mth.clamp(flat * 0.12, 0.08, 0.36), 0.22, 0.34);
        setState(FLYING);
        flapNoise(false, up);
        if (climbing == 0 && getBoundingBox().inflate(0.4).intersects(prey.getBoundingBox())) {
            doHurtTarget(prey);
            climbing = 35;
            float yaw = getYRot() * Mth.DEG_TO_RAD;
            pullUp = prey.position().add(-Mth.sin(yaw) * 6, 5, Mth.cos(yaw) * 6);
        }
    }

    // ---------- Comida y doma ----------

    public boolean isEating() {
        return entityData.get(EATING);
    }

    /** Carne que lleva comida de la mano, de las {@link #MEAT_NEEDED} necesarias. */
    public int fed() {
        return fed;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(EATING, false);
        builder.define(CARRYING, false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Meat", fed);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        fed = tag.getInt("Meat");
    }

    private void startEating() {
        eating = EAT_TICKS;
        calm = CALM_TICKS;
        entityData.set(EATING, true);
        getNavigation().stop();
        playSound(SoundEvents.PARROT_EAT, 0.8f, 0.6f);
    }

    private void eat(ItemStack food) {
        if (--eating <= 0) {
            entityData.set(EATING, false);
        } else if (eating % 8 == 0) {
            playSound(SoundEvents.PARROT_EAT, 0.8f, 0.55f + random.nextFloat() * 0.15f);
            Vec3 mouth = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.8));
            ((ServerLevel) level()).sendParticles(new ItemParticleOption(ParticleTypes.ITEM, food),
                    mouth.x, mouth.y + 0.1, mouth.z, 4, 0.1, 0.05, 0.1, 0.03);
        }
    }

    private boolean isBait(ItemEntity item) {
        return item.isAlive() && item.getItem().is(Items.ROTTEN_FLESH);
    }

    /** Carne podrida en el suelo, a la vista, aunque esté dando vueltas muy arriba. */
    private ItemEntity findMeat() {
        return level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(32, 40, 32),
                        e -> isBait(e) && e.onGround()).stream()
                .filter(e -> clear(position().add(0, getEyeHeight(), 0), e.position().add(0, 0.5, 0)))
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** Baja planeando hasta la carne, se acerca andando y se la come allí mismo (no se la lleva). */
    private void fetch() {
        if (!isBait(meat) || ++meatTime > 600) {
            meat = null;
            return;
        }
        double flat = Math.hypot(meat.getX() - getX(), meat.getZ() - getZ());
        double dy = meat.getY() - getY();
        if (airborne()) {
            airTime++;
            fallDistance = 0;
            double up = steer(meat.position(), dy + Math.min(flat * 0.45, 3), flat < 3 ? 12f : 5.5f,
                    Mth.clamp(flat * 0.07, 0.05, FLIGHT.cruise()), FLIGHT.rise(), 0.24);
            setState(flat < 1.5 ? LANDING : FLYING);
            flapNoise(flat < 1.5, up);
            if (airTime > 10 && (onGround() || (flat < 0.5 && Math.abs(dy) < 0.5))) setDown();
        } else if (flat < 1.3 && Math.abs(dy) < 1.5) {
            ItemStack stack = meat.getItem().copy();
            stack.shrink(1);
            if (stack.isEmpty()) meat.discard();
            else meat.setItem(stack);
            meat = null;
            startEating();
        } else if (flat < 8 && Math.abs(dy) < 2) {
            getLookControl().setLookAt(meat);
            if (meatTime % 10 == 1) getNavigation().moveTo(meat.getX(), meat.getY(), meat.getZ(), 1.0);
        } else {
            takeOff(List.of(), null);
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean meaty = stack.is(ItemTags.MEAT);
        if (meaty && !airborne() && !isTamed()) {
            if (!level().isClientSide) {
                // De la mano coge todo lo que le falte, de una vez o en varias.
                int give = Math.min(stack.getCount(), MEAT_NEEDED - fed);
                stack.consume(give, player);
                fed += give;
                meat = null;
                startEating();
                if (fed >= MEAT_NEEDED) {
                    tame(player.getUUID());
                    calm = 0;
                    player.displayClientMessage(Component.translatable("entity.voley.vulture.tamed"), true);
                    ((ServerLevel) level()).sendParticles(ParticleTypes.HEART, getX(), getY() + 1, getZ(), 9, 0.4, 0.3, 0.4, 0.02);
                } else {
                    player.displayClientMessage(Component.translatable("entity.voley.vulture.fed", fed, MEAT_NEEDED), true);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (meaty && isTamed() && getHealth() < getMaxHealth()) {
            if (!level().isClientSide) {
                stack.consume(1, player);
                heal(4);
                startEating();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !isInvulnerableTo(source)) {
            calm = 0;
            eating = 0;
            meat = null;
            entityData.set(EATING, false);
        }
        return super.hurt(source, amount);
    }

    // ---------- Rescate ----------

    /** ¿Lleva a alguien colgando de las garras? */
    public boolean carrying() {
        return entityData.get(CARRYING);
    }

    public void startRescue(ServerPlayer player, Vec3 spot) {
        fromArm = perchedOn() == player.getId();
        if (perched()) release();
        forgetTarget();
        returning = false;
        sitting = false;
        calm = 0;
        rescued = player;
        rescueSpot = spot;
        rescueTicks = 0;
        rescuedY = player.getY();
        getNavigation().stop();
        noPhysics = true;
        setNoGravity(true);
        setOnGround(false);
        setState(FLYING);
        playSound(Voley.VULTURE_AMBIENT, 2f, 1.3f);
    }

    /** Se lanza a por quien cae, lo sube en vertical y lo deja sobre el bloque del que cayó. */
    private void rescue() {
        ServerPlayer player = rescued;
        if (!player.isAlive() || player.hasDisconnected() || player.level() != level() || player.isSpectator()
                || ++rescueTicks > 600) {
            endRescue();
            return;
        }
        airTime++;
        fallDistance = 0;
        if (!carrying()) {
            double drop = Math.max(0, rescuedY - player.getY());
            rescuedY = player.getY();
            if (player.onGround() || player.isInWater()) {
                endRescue();
                return;
            }
            Vec3 to = player.position().add(0, GRIP, 0).subtract(position());
            double step = Math.max(1.2, drop + 0.8);
            // Si ya casi toca el suelo, no hay tiempo de volar hasta él.
            boolean urgent = !level().noCollision(player.getBoundingBox().expandTowards(0, -Math.max(4, drop * 4), 0))
                    || player.getY() < level().getMinBuildHeight();
            if (to.length() <= step + 0.5 || urgent) {
                grab(player);
            } else {
                carry(to.normalize().scale(step));
            }
            return;
        }
        if (player.getVehicle() != this) {
            endRescue();
            return;
        }
        player.resetFallDistance();
        Vec3 over = rescueSpot.add(0, 0.6 + GRIP, 0);
        // Primero sube recto y luego va hacia el bloque.
        Vec3 goal = getY() < over.y - 0.1 ? new Vec3(getX(), over.y, getZ()) : over;
        Vec3 to = goal.subtract(position());
        if (position().distanceTo(over) < 0.2) {
            player.stopRiding();
            player.teleportTo(rescueSpot.x, rescueSpot.y, rescueSpot.z);
            player.resetFallDistance();
            endRescue();
        } else {
            carry(to.length() > CARRY_SPEED ? to.normalize().scale(CARRY_SPEED) : to);
        }
    }

    /** El movimiento lo hace {@code travel}, atravesando lo que haga falta. */
    private void carry(Vec3 motion) {
        setDeltaMovement(motion);
        if (motion.horizontalDistanceSqr() > 0.0025) {
            float yaw = (float) (Mth.atan2(motion.z, motion.x) * Mth.RAD_TO_DEG) - 90f;
            setYRot(yaw);
            yBodyRot = yaw;
            yHeadRot = yaw;
        }
    }

    private void grab(ServerPlayer player) {
        setPos(player.getX(), player.getY() + GRIP, player.getZ());
        setDeltaMovement(Vec3.ZERO);
        player.stopRiding();
        if (player.startRiding(this, true)) {
            entityData.set(CARRYING, true);
            player.resetFallDistance();
            playSound(Voley.VULTURE_FLAP, 1f, 0.8f);
        } else {
            endRescue();
        }
    }

    private void endRescue() {
        entityData.set(CARRYING, false);
        // Si el rescate se corta a medias, que no se estrelle.
        for (Entity passenger : getPassengers()) softFall(passenger);
        ejectPassengers();
        noPhysics = false;
        setDeltaMovement(Vec3.ZERO);
        rescued = null;
        // Si salió del brazo, vuelve a él.
        if (fromArm) {
            returning = true;
            returnTime = 0;
        }
    }

    private static void softFall(Entity passenger) {
        if (passenger instanceof LivingEntity living) living.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200));
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        // Colgando: el jugador resta 0.6 (su punto de montura).
        return new Vec3(0, 0.6 - GRIP, 0);
    }

    // ---------- Brazo ----------

    public static boolean onArm(Player player) {
        return riding(player).stream().anyMatch(b -> b instanceof Vulture);
    }

    /** El brazo que no se usa para golpear. */
    public static HumanoidArm arm(Player player) {
        return player.getMainArm().getOpposite();
    }

    @Override
    protected void tryPerch(Player player) {
        if (onArm(player)) return;
        returning = false;
        perchOn(player, ARM);
        playSound(Voley.VULTURE_FLAP, 0.6f, 1.1f);
    }

    @Override
    protected void forgetTarget() {
        meat = null;
        prey = null;
        ordered = false;
        eating = 0;
        entityData.set(EATING, false);
    }

    /** Cruzado sobre el antebrazo, algo vuelto hacia fuera para que la cola no le dé en la cara a quien lo lleva. */
    @Override
    protected float perchYaw(Player host, float partial) {
        return super.perchYaw(host, partial) + (arm(host) == HumanoidArm.LEFT ? -ARM_TURN : ARM_TURN);
    }

    @Override
    public Vec3 perchPoint(Player host, float partial) {
        double size = host.getScale();
        float yaw = super.perchYaw(host, partial);
        double side = arm(host) == HumanoidArm.LEFT ? -0.54 : 0.54;
        return host.getPosition(partial).add(right(yaw).scale(side * size))
                .add(Vec3.directionFromRotation(0, yaw).scale(0.33 * size))
                // Un pelín hundido: las garras agarran el brazo en vez de flotar encima.
                .add(0, (host.isCrouching() ? 1.15 : 1.37) * size, 0);
    }

    /** Su dueño ha golpeado a alguien: el que lleva en el brazo sale a por ello. */
    public static void sic(Player player, LivingEntity target) {
        for (FlyingBird bird : riding(player)) {
            if (bird instanceof Vulture vulture && player.getUUID().equals(vulture.owner) && !vulture.isBaby() && vulture.mayAttack(player, target)) {
                vulture.release();
                vulture.takeOff(List.of(), null);
                vulture.prey = target;
                vulture.ordered = true;
                vulture.huntTime = 0;
                vulture.climbing = 0;
            }
        }
    }

    /** Ni a los suyos ni a quien el dueño no pueda hacer daño. */
    private boolean mayAttack(Player master, LivingEntity target) {
        if (target == this || !target.isAlive() || target.isInvulnerable() || target instanceof ArmorStand) return false;
        if (target instanceof Player other) {
            return !other.isCreative() && !other.isSpectator() && master.canHarmPlayer(other);
        }
        if (target instanceof FlyingBird bird) return !master.getUUID().equals(bird.owner);
        return !(target instanceof OwnableEntity pet && master.getUUID().equals(pet.getOwnerUUID()));
    }

    /** Vuela de vuelta al brazo; si tarda demasiado, aparece en él. */
    private boolean comeBack() {
        Player host = level().getPlayerByUUID(owner);
        if (host == null || !canCarry(host) || onArm(host)) {
            returning = false;
            return false;
        }
        Vec3 spot = perchPoint(host, 1f);
        if (position().distanceTo(spot) < 1.2 || ++returnTime > 200) {
            tryPerch(host);
            return true;
        }
        if (!airborne()) takeOff(List.of(), null);
        airTime++;
        fallDistance = 0;
        double flat = Math.hypot(spot.x - getX(), spot.z - getZ());
        double up = steer(spot, (spot.y - getY()) * 1.5 + Math.min(flat * 0.3, 2), 12f,
                Mth.clamp(flat * 0.12, 0.1, 0.36), 0.22, 0.3);
        setState(FLYING);
        flapNoise(false, up);
        return true;
    }

    public LivingEntity prey() {
        return prey;
    }

    @Override
    protected boolean busy() {
        return perched() || sitting || meat != null || eating > 0 || calm > 0;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (rescued != null) {
            leaveHouse();
            rescue();
            return;
        }
        // Guardado a medias de un rescate: que nadie se quede colgando.
        if (isVehicle()) {
            for (Entity passenger : getPassengers()) softFall(passenger);
            ejectPassengers();
        }
        if (perched()) return;
        if (prey == null && !returning && homeStep()) return;
        if (huntCooldown > 0) huntCooldown--;
        if (calm > 0) calm--;
        if (!isTamed()) {
            // La carne podrida le puede más que una presa.
            if (meat == null && calm == 0 && tickCount % 10 == 0) {
                meat = findMeat();
                meatTime = 0;
                if (meat != null) prey = null;
            }
            if (meat == null && calm == 0 && prey == null && huntCooldown == 0 && tickCount % 10 == 0 && !isBaby()) {
                prey = findPrey();
                huntTime = 0;
                climbing = 0;
                if (prey != null && !airborne()) takeOff(List.of(), null);
            }
        }
        if (meat != null) {
            fetch();
            return;
        }
        if (prey != null) {
            hunt();
            return;
        }
        if (returning && comeBack()) return;
        if (airborne()) {
            fly();
            return;
        }
        if (eating > 0) {
            getNavigation().stop();
            eat(new ItemStack(Items.ROTTEN_FLESH));
            return;
        }
        boolean falling = isInWater() || (!onGround() && fallDistance > 1.5f);
        if (isTamed() || calm > 0) {
            if (falling) takeOff();
            else if (sitting || calm > 0) getNavigation().stop();
            else follow();
            return;
        }
        boolean scared = tickCount % 5 == 0 && level().getNearestPlayer(getX(), getY(), getZ(), 4.0,
                EntitySelector.NO_CREATIVE_OR_SPECTATOR.and(p -> !p.isShiftKeyDown())) != null;
        // No comparte sitio: de dos buitres juntos, uno se va.
        boolean company = tickCount % 40 == 0
                && others(getBoundingBox().inflate(10, 6, 10)).stream().anyMatch(v -> v.getId() < getId());
        if (scared || company || falling || --rest <= 0) takeOff();
    }
}
