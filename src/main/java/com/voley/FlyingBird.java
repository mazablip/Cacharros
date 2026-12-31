package com.voley;

import java.util.ArrayDeque;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Ave que anda por el suelo y vuela por una ruta de puntos hasta posarse. El vuelo lo decide el servidor (giros
 * limitados, rampa de aterrizaje) y el cliente calcula aleteo, alabeo y cabeceo a partir de cómo se mueve.
 * Cada especie elige sus rutas en {@link #takeOff()} y ajusta las cifras de vuelo.
 */
public abstract class FlyingBird extends PathfinderMob {
    public static final int GROUND = 0;
    public static final int FLYING = 1;
    public static final int LANDING = 2;
    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(FlyingBird.class, EntityDataSerializers.BYTE);

    private static final EntityDataAccessor<Boolean> TAMED = SynchedEntityData.defineId(FlyingBird.class, EntityDataSerializers.BOOLEAN);
    /** Jugador en el que va posado (id de entidad; -1: en ninguno) y sitio. */
    private static final EntityDataAccessor<Integer> PERCH_ON = SynchedEntityData.defineId(FlyingBird.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> PERCH_SLOT = SynchedEntityData.defineId(FlyingBird.class, EntityDataSerializers.BYTE);

    /** Las crías (salen de los huevos) miden la mitad, no ponen y no echan a volar por su cuenta. */
    private static final EntityDataAccessor<Boolean> BABY = SynchedEntityData.defineId(FlyingBird.class, EntityDataSerializers.BOOLEAN);
    public static final int BABY_TICKS = 24000;

    /** Mandada a quedarse y ya en el suelo: se echa, y así se distingue de la que te sigue. */
    private static final EntityDataAccessor<Boolean> SAT = SynchedEntityData.defineId(FlyingBird.class, EntityDataSerializers.BOOLEAN);

    /** Metida en su caseta: no se ve, no se toca y no hace ruido. */
    private static final EntityDataAccessor<Boolean> HOUSED = SynchedEntityData.defineId(FlyingBird.class, EntityDataSerializers.BOOLEAN);
    private static final double HOUSE_NEAR = 16;
    private static final double HOUSE_RANGE = 64;

    // Caseta (servidor).
    private BlockPos house;
    private String houseWorld = "";
    private boolean heading;
    private int headingTime;
    /** Sacada de la caseta de noche: no vuelve a entrar sola hasta el día siguiente. */
    private boolean outTonight;

    // Cría y huevos (servidor).
    private int growTime;
    private int eggTime;

    // Doma (servidor).
    protected UUID owner;
    protected boolean sitting;

    // Vuelo (servidor).
    private final ArrayDeque<Vec3> route = new ArrayDeque<>();
    private Vec3 perch;
    protected int rest;
    private int legTime;
    protected int airTime;
    /** Para detectar aves clavadas: dónde estaba hace un segundo y cuántas veces seguidas no ha avanzado. */
    private Vec3 checkedAt;
    private int jams;
    /** Atascos deshechos (para las pruebas). */
    public int unjammed;

    // Animación (cliente).
    private float flapPhase, oFlapPhase, flapAmp, oFlapAmp, bank, oBank, climb, oClimb, sit, oSit;

    protected FlyingBird(EntityType<? extends FlyingBird> type, Level level) {
        super(type, level);
        rest = nextRest();
        eggTime = nextEggTime();
    }

    /** Cifras de vuelo de una especie: velocidades en bloques por tick y giros en grados por tick. */
    public record Flight(double cruise, float turnFar, float turnNear, double arrive, int legTicks, int airTicks,
            double rise, double sink, float bankGain, float bankMax) {
    }

    protected abstract Flight flight();

    /** Ticks que pasa en el suelo antes de volver a volar. */
    protected abstract int nextRest();

    /** Elige una ruta y echa a volar. */
    public abstract void takeOff();

    /** Amplitud del aleteo (0 = planea) en este tick de vuelo, visto desde el cliente. */
    protected abstract float flapAmplitude(double dy);

    /** Avance de la fase del aleteo por tick. */
    protected abstract float flapSpeed(double dy);

    /** ¿Ha llegado ya a este punto de la ruta? */
    protected boolean reached(Vec3 point) {
        return position().distanceTo(point) < flight().arrive();
    }

    /** Puntos a los que el ave no quiere ir. */
    protected boolean forbidden(Vec3 point) {
        return false;
    }

    protected boolean forbiddenPath(Vec3 from, Vec3 to) {
        return false;
    }

    /** ¿Está ocupada en el suelo? Entonces no pasea. */
    protected boolean busy() {
        return false;
    }

    /** Justo antes de despegar. */
    protected void leaveGround() {
    }

    /** En cada tick de vuelo, para el ruido de las alas. */
    protected void flapNoise(boolean braking, double up) {
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, (byte) GROUND);
        builder.define(TAMED, false);
        builder.define(PERCH_ON, -1);
        builder.define(PERCH_SLOT, (byte) 0);
        builder.define(BABY, false);
        builder.define(SAT, false);
        builder.define(HOUSED, false);
    }

    public int state() {
        return entityData.get(STATE);
    }

    /** Fija la postura sin pasar por la IA (lo usan el vuelo y las pruebas). */
    public void setState(int state) {
        entityData.set(STATE, (byte) state);
    }

    public boolean airborne() {
        return state() != GROUND;
    }

    /** ¿Está echada esperando? (Lo decide el servidor.) */
    public boolean sat() {
        return entityData.get(SAT);
    }

    /** Cuánto lleva de echarse, de 0 (de pie) a 1, para que se agache poco a poco. */
    public float sit(float partial) {
        return Mth.lerp(partial, oSit, sit);
    }

    /** ¿Puede ir mirando a los jugadores y alrededor? */
    protected boolean canLook() {
        return !perched();
    }

    protected void addGroundGoals(double speed) {
        goalSelector.addGoal(1, new WaterAvoidingRandomStrollGoal(this, speed, 0.02f) {
            @Override
            public boolean canUse() {
                return !airborne() && !busy() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !airborne() && !busy() && super.canContinueToUse();
            }

            @Override
            protected Vec3 getPosition() {
                Vec3 spot = super.getPosition();
                return spot == null || forbidden(spot) ? null : spot;
            }
        });
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8f) {
            @Override
            public boolean canUse() {
                return !airborne() && canLook() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !airborne() && canLook() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(3, new RandomLookAroundGoal(this) {
            @Override
            public boolean canUse() {
                return !airborne() && canLook() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !airborne() && canLook() && super.canContinueToUse();
            }
        });
    }

    /** Vuelo por los puntos dados hasta posarse en {@code landing} (null: que lo busque al llegar). */
    public void takeOff(List<Vec3> points, Vec3 landing) {
        leaveGround();
        route.clear();
        route.addAll(points);
        perch = landing;
        legTime = 0;
        airTime = 0;
        getNavigation().stop();
        setState(FLYING);
        setNoGravity(true);
        setOnGround(false);
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        setDeltaMovement(-Mth.sin(yaw) * 0.08, 0.3, Mth.cos(yaw) * 0.08);
    }

    protected void setDown() {
        setState(GROUND);
        setNoGravity(false);
        route.clear();
        perch = null;
        rest = nextRest();
        Vec3 v = getDeltaMovement();
        setDeltaMovement(v.x * 0.3, Math.min(v.y, 0), v.z * 0.3);
    }

    /** Un tick de vuelo. */
    protected void fly() {
        Flight f = flight();
        airTime++;
        legTime++;
        fallDistance = 0;
        // Un peligro aparecido en pleno vuelo anula los puntos que caigan en su zona.
        route.removeIf(this::forbidden);
        if (perch != null && forbidden(perch)) perch = null;
        boolean landing = route.isEmpty();
        if (landing && perch == null) {
            perch = findPerch(position());
            legTime = 0;
            if (perch == null) {
                setDown();
                return;
            }
        }
        Vec3 target = landing ? perch : route.peekFirst();
        double dx = target.x - getX();
        double dz = target.z - getZ();
        double flat = Math.hypot(dx, dz);
        // Al aterrizar baja en rampa hacia el sitio en vez de dejarse caer encima.
        double dy = target.y - getY() + (landing ? Math.min(flat * 0.45, 3.0) : 0);
        double speed = landing ? Mth.clamp(flat * 0.07, 0.05, f.cruise()) : f.cruise();
        double up = steer(target, dy, flat < 3 ? f.turnNear() : f.turnFar(), speed, f.rise(), f.sink());
        boolean braking = landing && flat < 1.5;
        setState(braking ? LANDING : FLYING);
        flapNoise(braking, up);

        if (!landing) {
            if (reached(target) || legTime > f.legTicks() || (horizontalCollision && legTime > 10)) {
                route.pollFirst();
                legTime = 0;
            }
            if (airTime > f.airTicks()) route.clear();
        } else if (airTime > 10 && (onGround() || (flat < 0.35 && Math.abs(target.y - getY()) < 0.35))) {
            setDown();
        } else if (legTime > 200) {
            setDown();
        }
    }

    /** Gira poco a poco hacia el punto y ajusta la velocidad. Devuelve la velocidad vertical resultante. */
    protected double steer(Vec3 target, double dy, float turn, double speed, double rise, double sink) {
        double dx = target.x - getX();
        double dz = target.z - getZ();
        float want = Math.hypot(dx, dz) > 0.3 ? (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f : getYRot();
        float yaw = Mth.approachDegrees(getYRot(), want, turn);
        Vec3 v = getDeltaMovement();
        double forward = v.horizontalDistance();
        forward += (speed - forward) * 0.15;
        double up = v.y + (Mth.clamp(dy * 0.1, -sink, rise) - v.y) * 0.18;
        if (horizontalCollision) up = 0.2;
        if (isInWater()) up = 0.25;
        float rad = yaw * Mth.DEG_TO_RAD;
        setDeltaMovement(-Mth.sin(rad) * forward, up, Mth.cos(rad) * forward);
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
        return up;
    }

    protected double surface(double x, double z) {
        return level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
    }

    protected boolean loaded(double x, double z) {
        return level().hasChunkAt(BlockPos.containing(x, getY(), z));
    }

    /** Sitio donde posarse: lo más alto de una columna cercana (suelo, tejado o copa de árbol), a la vista. */
    protected Vec3 findPerch(Vec3 from) {
        for (int i = 0; i < 16; i++) {
            int x = Mth.floor(from.x) + random.nextInt(17) - 8;
            int z = Mth.floor(from.z) + random.nextInt(17) - 8;
            if (!level().hasChunkAt(BlockPos.containing(x, from.y, z))) continue;
            int y = level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            if (Math.abs(y - from.y) > 12 || !level().getFluidState(new BlockPos(x, y - 1, z)).isEmpty()) continue;
            Vec3 spot = new Vec3(x + 0.5, y, z + 0.5);
            if (forbidden(spot) || (!forbidden(from) && forbiddenPath(from, spot))) continue;
            if (level().noCollision(this, getBoundingBox().move(spot.subtract(position()))) && roomy(from, spot.add(0, 0.3, 0))) {
                return spot;
            }
        }
        // Bajo techo: el primer suelo que haya debajo.
        BlockPos.MutableBlockPos pos = BlockPos.containing(from).mutable();
        for (int i = 0; i < 24; i++, pos.move(0, -1, 0)) {
            if (!level().getBlockState(pos.below()).blocksMotion()) continue;
            Vec3 floor = new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            return forbidden(floor) ? null : floor;
        }
        return null;
    }

    /** ¿Cabe el cuerpo entero de aquí a allí? {@link #clear} solo mira una línea y roza las esquinas. */
    protected boolean roomy(Vec3 from, Vec3 to) {
        Vec3 step = to.subtract(from);
        int n = Mth.ceil(step.length() / 0.4);
        for (int i = 1; i <= n; i++) {
            Vec3 at = from.add(step.scale(i / (double) n));
            if (!level().noCollision(this, getBoundingBox().move(at.subtract(position())).deflate(0.02))) return false;
        }
        return true;
    }

    /** Un punto a unos pasos al que se puede ir en línea recta sin rozar nada, o null. */
    private Vec3 wayOut() {
        int start = random.nextInt(8);
        for (double reach : new double[]{3, 1.5}) {
            for (double up : new double[]{0, 1.5, -1.5}) {
                for (int i = 0; i < 8; i++) {
                    double a = (start + i) * Math.PI / 4;
                    Vec3 to = position().add(Math.cos(a) * reach, up, Math.sin(a) * reach);
                    if (roomy(position(), to)) return to;
                }
            }
        }
        return null;
    }

    /** Un ave que vuela pegada a algo y no avanza se saca de ahí; si no hay manera, se posa. */
    private void unjam() {
        if (!airborne() || perched() || isPassenger() || isVehicle() || noPhysics || isNoAi() || guided() || heading) {
            checkedAt = null;
            jams = 0;
            return;
        }
        if (tickCount % 20 != 0) return;
        Vec3 at = position();
        boolean still = checkedAt != null && at.distanceToSqr(checkedAt) < 0.36
                && !level().noCollision(this, getBoundingBox().inflate(0.15));
        checkedAt = at;
        if (!still) {
            jams = 0;
            return;
        }
        unjammed++;
        jams++;
        // A la segunda se olvida de lo que perseguía: es lo que lo tenía empujando la pared.
        if (jams >= 2) forgetTarget();
        route.clear();
        perch = null;
        legTime = 0;
        Vec3 way = jams < 4 ? wayOut() : null;
        if (way == null) {
            setDown();
            jams = 0;
            return;
        }
        route.add(way);
        Vec3 push = way.subtract(at).normalize().scale(0.2);
        float yaw = (float) (Mth.atan2(push.z, push.x) * Mth.RAD_TO_DEG) - 90f;
        setYRot(yaw);
        yBodyRot = yaw;
        setDeltaMovement(push);
    }

    protected boolean clear(Vec3 from, Vec3 to) {
        return level().clip(new ClipContext(from.add(0, 0.2, 0), to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this))
                .getType() == HitResult.Type.MISS;
    }

    @Override
    public void travel(Vec3 input) {
        if (perched() || housed()) return;
        if (airborne() && !level().isClientSide) {
            move(MoverType.SELF, getDeltaMovement());
            return;
        }
        super.travel(input);
    }

    @Override
    public void tick() {
        super.tick();
        if (perched()) {
            Player host = level().getEntity(perchedOn()) instanceof Player player ? player : null;
            if (!level().isClientSide && (host == null || !canCarry(host))) {
                getDown();
            } else if (host != null) {
                followHost(host);
            }
        } else if (level().isClientSide) {
            noPhysics = false;
        }
        if (!canLook() && !perched()) {
            // Ni el cuerpo ni la cabeza se giran hacia nadie.
            yBodyRot = yBodyRotO = getYRot();
            yHeadRot = yHeadRotO = getYRot();
        }
        if (level().isClientSide) {
            animate();
        } else {
            unjam();
            entityData.set(SAT, sitting && !airborne() && !perched() && !isPassenger() && (onGround() || isNoAi()));
            if (isAlive()) growOrLay();
        }
    }

    // ---------- Caseta ----------

    public boolean housed() {
        return entityData.get(HOUSED);
    }

    public BlockPos house() {
        return house;
    }

    public void setHouse(BlockPos pos) {
        leaveHouse();
        house = pos.immutable();
        houseWorld = level().dimension().location().toString();
        heading = false;
        outTonight = false;
        setPersistenceRequired();
    }

    /** Aparece ya metida en la caseta (venía guardada dentro del objeto). */
    void moveIn(BlockPos pos, BlockState state) {
        setHouse(pos);
        enter(state);
    }

    /** La llaman a la puerta: sale y deja de estar mandada a quedarse. */
    public void callOut() {
        sitting = false;
        outTonight = night();
        leaveHouse();
    }

    private boolean night() {
        long time = level().getDayTime() % 24000;
        return level().dimensionType().natural() && time >= 12500 && time < 23500;
    }

    /** Ir a la caseta y quedarse dentro. Devuelve true mientras sea eso lo que está haciendo. */
    protected boolean homeStep() {
        if (house == null || !level().dimension().location().toString().equals(houseWorld)) return false;
        if (!level().hasChunkAt(house)) return housed();
        BlockState state = level().getBlockState(house);
        if (!(state.getBlock() instanceof BirdHouseBlock)) {
            leaveHouse();
            house = null;
            heading = false;
            return false;
        }
        boolean night = night();
        if (!night) outTonight = false;
        double away = position().distanceTo(Vec3.atCenterOf(house));
        boolean wants = (night && !outTonight && away < HOUSE_RANGE) || (sitting && away < HOUSE_NEAR);
        if (housed()) {
            if (!wants) {
                leaveHouse();
                return false;
            }
            noPhysics = true;
            setNoGravity(true);
            setDeltaMovement(Vec3.ZERO);
            return true;
        }
        if (!wants) {
            heading = false;
            return false;
        }
        if (!heading) {
            heading = true;
            headingTime = 0;
        }
        getNavigation().stop();
        Vec3 door = BirdHouseBlock.door(state, house);
        // Si en diez segundos no encuentra la puerta (algo por medio), entra igual.
        if (position().distanceTo(door) < 0.8 || ++headingTime > 200) {
            enter(state);
            return true;
        }
        if (!airborne()) takeOff(List.of(), door);
        double flat = Math.hypot(door.x - getX(), door.z - getZ());
        Vec3 aim = flat > 2.5 ? door.add(0, 1.5, 0) : door;
        Flight f = flight();
        steer(aim, aim.y - getY(), 25f, Mth.clamp(flat * 0.1, 0.05, f.cruise()), f.rise(), f.sink());
        setState(flat < 1.5 ? LANDING : FLYING);
        flapNoise(flat < 1.5, getDeltaMovement().y);
        return true;
    }

    private void enter(BlockState state) {
        heading = false;
        setState(GROUND);
        route.clear();
        perch = null;
        setNoGravity(true);
        noPhysics = true;
        setDeltaMovement(Vec3.ZERO);
        moveTo(house.getX() + 0.5, house.getY() + 0.3, house.getZ() + 0.5, getYRot(), 0);
        entityData.set(HOUSED, true);
        level().setBlock(house, state.setValue(BirdHouseBlock.OCCUPIED, true), 3);
        level().playSound(null, house, SoundEvents.WOOD_PLACE, getSoundSource(), 0.4f, 1.6f);
    }

    public void leaveHouse() {
        if (!housed()) return;
        entityData.set(HOUSED, false);
        noPhysics = false;
        setNoGravity(false);
        rest = nextRest();
        if (house == null || !level().dimension().location().toString().equals(houseWorld)) return;
        BlockState state = level().getBlockState(house);
        if (!(state.getBlock() instanceof BirdHouseBlock)) return;
        level().setBlock(house, state.setValue(BirdHouseBlock.OCCUPIED, false), 3);
        Vec3 door = BirdHouseBlock.door(state, house);
        Vec3 spot = door;
        for (int up = 0; up < 3; up++) {
            spot = door.add(0, up, 0);
            if (level().noCollision(this, getBoundingBox().move(spot.subtract(position())))) break;
        }
        moveTo(spot.x, spot.y, spot.z, state.getValue(BirdHouseBlock.FACING).toYRot(), 0);
        level().playSound(null, house, SoundEvents.WOOD_BREAK, getSoundSource(), 0.3f, 1.6f);
    }

    @Override
    public boolean isInvisible() {
        return housed() || super.isInvisible();
    }

    @Override
    public boolean isSilent() {
        return housed() || super.isSilent();
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return !housed() && super.canBeSeenAsEnemy();
    }

    // ---------- Huevos y crías ----------

    /** El huevo que pone esta especie; null si no pone. */
    protected Item laidEgg() {
        return null;
    }

    private int nextEggTime() {
        // Como las gallinas: entre 5 y 10 minutos.
        return 6000 + random.nextInt(6000);
    }

    /** Ticks que faltan para el siguiente huevo (las pruebas lo adelantan). */
    public void setEggTime(int ticks) {
        eggTime = ticks;
    }

    private void growOrLay() {
        if (housed()) return;
        if (isBaby()) {
            rest = Math.max(rest, 100);
            if (--growTime <= 0) setBaby(false);
        } else if (laidEgg() != null && --eggTime <= 0 && onGround() && !airborne() && !perched() && !isPassenger() && !isInWater()) {
            eggTime = nextEggTime();
            spawnAtLocation(laidEgg());
            playSound(SoundEvents.CHICKEN_EGG, 1f, 1f + (random.nextFloat() - random.nextFloat()) * 0.2f);
        }
    }

    @Override
    public boolean isBaby() {
        return entityData.get(BABY);
    }

    @Override
    public void setBaby(boolean baby) {
        entityData.set(BABY, baby);
        growTime = baby ? BABY_TICKS : 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (BABY.equals(key)) refreshDimensions();
        super.onSyncedDataUpdated(key);
    }

    /** Recién salida de un huevo lanzado: una cría salvaje de su especie. */
    public void hatch(ServerLevelAccessor level) {
        finalizeSpawn(level, level.getCurrentDifficultyAt(blockPosition()), MobSpawnType.TRIGGERED, null);
        setBaby(true);
    }

    // ---------- Doma ----------

    public boolean isTamed() {
        return entityData.get(TAMED);
    }

    public UUID owner() {
        return owner;
    }

    public boolean isSitting() {
        return sitting;
    }

    public void tame(UUID player) {
        owner = player;
        sitting = false;
        entityData.set(TAMED, true);
        setPersistenceRequired();
    }

    /** Al manso, con la mano vacía: agachado se sube encima; si no, se le manda quedarse o seguir. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isTamed() && hand == InteractionHand.MAIN_HAND && player.getItemInHand(hand).isEmpty()) {
            if (!level().isClientSide && player.getUUID().equals(owner)) {
                if (player.isShiftKeyDown()) {
                    tryPerch(player);
                    return InteractionResult.CONSUME;
                }
                sitting = !sitting;
                getNavigation().stop();
                player.displayClientMessage(
                        Component.translatable(getType().getDescriptionId() + (sitting ? ".sit" : ".follow")), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    /** ¿Va dirigida punto a punto (un recado)? Entonces no cuenta como atascada. */
    protected boolean guided() {
        return false;
    }

    /** Deja lo que estuviera yendo a buscar. */
    protected void forgetTarget() {
    }

    /** El ave mansa vuela hasta su dueño cuando se le aleja; si está muy lejos, aparece a su lado. */
    protected boolean follow() {
        if (owner == null || tickCount % 10 != 0) return false;
        Player player = level().getPlayerByUUID(owner);
        if (player == null || player.isSpectator() || distanceToSqr(player) < 10 * 10) return false;
        Vec3 spot = spotNear(player.position());
        if (distanceToSqr(player) > 32 * 32) {
            getNavigation().stop();
            moveTo(spot.x, spot.y, spot.z, getYRot(), 0);
        } else {
            forgetTarget();
            takeOff(List.of(), spot);
        }
        return true;
    }

    /** Un hueco en el suelo junto al sitio elegido, para no amontonarse. */
    protected Vec3 spotNear(Vec3 center) {
        for (int i = 0; i < 12; i++) {
            int x = Mth.floor(center.x) + random.nextInt(7) - 3;
            int z = Mth.floor(center.z) + random.nextInt(7) - 3;
            if (!loaded(x, z)) continue;
            double y = surface(x, z);
            if (Math.abs(y - center.y) > 1.5 || !level().getFluidState(BlockPos.containing(x, y - 1, z)).isEmpty()) continue;
            Vec3 spot = new Vec3(x + 0.5, y, z + 0.5);
            if (!forbidden(spot) && level().noCollision(this, getBoundingBox().move(spot.subtract(position())))) return spot;
        }
        return center;
    }

    // ---------- Posarse en un jugador ----------

    public boolean perched() {
        return entityData.get(PERCH_ON) >= 0;
    }

    /** Id del jugador que lo lleva, o -1. */
    public int perchedOn() {
        return entityData.get(PERCH_ON);
    }

    public int perchSlot() {
        return entityData.get(PERCH_SLOT);
    }

    /** Las aves que lleva encima un jugador. */
    public static List<FlyingBird> riding(Player player) {
        return player.level().getEntitiesOfClass(FlyingBird.class, player.getBoundingBox().inflate(4),
                b -> b.isAlive() && b.perchedOn() == player.getId());
    }

    protected static boolean canCarry(Player host) {
        return host.isAlive() && !host.isSpectator() && !host.isInWater() && !host.isFallFlying() && !host.isSleeping();
    }

    /** Se sube al jugador si queda un sitio libre para su especie. */
    protected abstract void tryPerch(Player player);

    /** Punto donde van las patas mientras va posado. */
    public abstract Vec3 perchPoint(Player host, float partial);

    protected float perchYaw(Player host, float partial) {
        return Mth.rotLerp(partial, host.yBodyRotO, host.yBodyRot);
    }

    protected static Vec3 right(float yaw) {
        float rad = yaw * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.cos(rad), 0, -Mth.sin(rad));
    }

    protected void perchOn(Player player, int slot) {
        getNavigation().stop();
        forgetTarget();
        sitting = false;
        setState(GROUND);
        entityData.set(PERCH_SLOT, (byte) slot);
        entityData.set(PERCH_ON, player.getId());
        setNoGravity(true);
        followHost(player);
    }

    /** Se suelta sin moverse del sitio. */
    protected void release() {
        entityData.set(PERCH_ON, -1);
        noPhysics = false;
        setNoGravity(false);
        setDeltaMovement(Vec3.ZERO);
    }

    /** Baja al suelo junto a quien lo llevaba. */
    public void getDown() {
        Entity host = level().getEntity(perchedOn());
        release();
        if (host != null && host.level() == level()) {
            Vec3 side = right(host.getYRot()).scale(perchSlot() == 1 || perchSlot() == 2 ? 0.8 : -0.8);
            Vec3 spot = host.position().add(side);
            if (!level().noCollision(this, getBoundingBox().move(spot.subtract(position())))) spot = host.position();
            setPos(spot.x, spot.y, spot.z);
        }
        rest = nextRest();
    }

    private void followHost(Player host) {
        Vec3 at = perchPoint(host, 1f);
        noPhysics = true;
        setPos(at.x, at.y, at.z);
        setDeltaMovement(Vec3.ZERO);
        float yaw = perchYaw(host, 1f);
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
        setOnGround(true);
        fallDistance = 0;
        walkAnimation.setSpeed(0);
    }

    @Override
    public boolean isPickable() {
        return !perched() && !housed() && super.isPickable();
    }

    @Override
    public boolean isPushable() {
        return !perched() && !housed() && super.isPushable();
    }

    @Override
    protected void doPush(Entity entity) {
        if (!perched() && !housed()) super.doPush(entity);
    }

    /** Posada no se asfixia ni la hiere (ni de rebote) quien la lleva. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return (housed() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))
                || (perched() && (source.is(DamageTypes.IN_WALL)
                || (source.getEntity() != null && source.getEntity().getId() == perchedOn())))
                || super.isInvulnerableTo(source);
    }

    /** Alabeo que corresponde a un giro (grados por tick). */
    protected float bankTarget(float yawDelta) {
        Flight f = flight();
        return Mth.clamp(yawDelta * f.bankGain(), -f.bankMax(), f.bankMax());
    }

    /** Cabeceo que corresponde a lo que ha subido y avanzado en un tick. */
    protected float climbTarget(double flat, double dy) {
        return Mth.clamp((float) Math.toDegrees(Math.atan2(dy, Math.max(flat, 0.1))), -30f, 35f);
    }

    private void animate() {
        double dx = getX() - xo;
        double dy = getY() - yo;
        double dz = getZ() - zo;
        boolean air = airborne();
        float wantBank = air ? bankTarget(Mth.wrapDegrees(yBodyRot - yBodyRotO)) : 0f;
        float wantClimb = air ? climbTarget(Math.hypot(dx, dz), dy) : 0f;
        oBank = bank;
        bank += (wantBank - bank) * 0.2f;
        oClimb = climb;
        climb += (wantClimb - climb) * 0.2f;
        float amp = air ? flapAmplitude(dy) : 0f;
        oFlapAmp = flapAmp;
        flapAmp += (amp - flapAmp) * 0.25f;
        oFlapPhase = flapPhase;
        if (air) flapPhase += flapSpeed(dy);
        oSit = sit;
        sit += ((sat() ? 1f : 0f) - sit) * 0.25f;
    }

    public float flapPhase(float partial) {
        return Mth.lerp(partial, oFlapPhase, flapPhase);
    }

    public float flapAmp(float partial) {
        return Mth.lerp(partial, oFlapAmp, flapAmp);
    }

    public float bank(float partial) {
        return Mth.lerp(partial, oBank, bank);
    }

    public float climb(float partial) {
        return Mth.lerp(partial, oClimb, climb);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !isInvulnerableTo(source)) {
            sitting = false;
            if (perched()) getDown();
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && !airborne() && isAlive() && !isNoAi()) takeOff();
        return hurt;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceSqr) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putBoolean("Sitting", sitting);
        tag.putInt("EggTime", eggTime);
        if (isBaby()) tag.putInt("Growing", growTime);
        if (house != null) {
            tag.putLong("House", house.asLong());
            tag.putString("HouseWorld", houseWorld);
            tag.putBoolean("Housed", housed());
            tag.putBoolean("OutTonight", outTonight);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) tame(tag.getUUID("Owner"));
        sitting = tag.getBoolean("Sitting");
        if (tag.contains("EggTime")) eggTime = tag.getInt("EggTime");
        entityData.set(BABY, tag.contains("Growing"));
        growTime = tag.getInt("Growing");
        // Si se guardó en pleno vuelo, que no se quede flotando.
        setNoGravity(false);
        if (tag.contains("House")) {
            house = BlockPos.of(tag.getLong("House"));
            houseWorld = tag.getString("HouseWorld");
            outTonight = tag.getBoolean("OutTonight");
            boolean inside = tag.getBoolean("Housed");
            entityData.set(HOUSED, inside);
            noPhysics = inside;
            setNoGravity(inside);
        }
    }
}
