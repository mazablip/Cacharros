package com.voley;

import java.util.ArrayDeque;
import java.util.Comparator;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
 * Cuervo: en el suelo camina a saltitos y picotea; cada cierto tiempo (o si se asusta) echa a volar, recorre unos
 * cuantos puntos del aire trazando curvas y baja planeando hasta posarse en otro sitio. Recoge semillas del suelo y
 * se las come. No se acerca a menos de {@link #SCARE_RADIUS} bloques de una calabaza tallada.
 */
public class Crow extends PathfinderMob {
    public static final int GROUND = 0;
    public static final int FLYING = 1;
    public static final int LANDING = 2;
    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(Crow.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> EATING = SynchedEntityData.defineId(Crow.class, EntityDataSerializers.BOOLEAN);
    private static final double CRUISE = 0.26;
    public static final double SCARE_RADIUS = 12;
    private static final int EAT_TICKS = 40;

    // Comida y espantapájaros (servidor).
    private ItemEntity seed;
    private int seedTime;
    private int eating;
    private final List<Vec3> pumpkins = new ArrayList<>();
    private long nextScan;

    // Vuelo (servidor).
    private final ArrayDeque<Vec3> route = new ArrayDeque<>();
    private Vec3 perch;
    private int rest;
    private int legTime;
    private int airTime;

    // Animación (cliente).
    private float flapPhase, oFlapPhase, flapAmp, oFlapAmp, bank, oBank, climb, oClimb;

    public Crow(EntityType<? extends Crow> type, Level level) {
        super(type, level);
        rest = 60 + random.nextInt(160);
        // La semilla que lleve en el pico se cae siempre si muere.
        setDropChance(EquipmentSlot.MAINHAND, 2f);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, (byte) GROUND);
        builder.define(EATING, false);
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

    public boolean isEating() {
        return entityData.get(EATING);
    }

    /** Pone una semilla en el pico y la postura de comer (la IA lo usa al recogerla; las pruebas, para posar). */
    public void hold(ItemStack stack) {
        setItemSlot(EquipmentSlot.MAINHAND, stack);
        eating = stack.isEmpty() ? 0 : EAT_TICKS;
        entityData.set(EATING, !stack.isEmpty());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new WaterAvoidingRandomStrollGoal(this, 1.0, 0.02f) {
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
                return spot == null || nearPumpkin(spot) ? null : spot;
            }
        });
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8f) {
            @Override
            public boolean canUse() {
                return !airborne() && super.canUse();
            }
        });
        goalSelector.addGoal(3, new RandomLookAroundGoal(this) {
            @Override
            public boolean canUse() {
                return !airborne() && super.canUse();
            }
        });
    }

    /** Vuelo al azar: de 2 a 5 puntos en el aire y después un sitio donde posarse. */
    public void takeOff() {
        List<Vec3> points = new ArrayList<>();
        Vec3 at = position();
        for (int i = 2 + random.nextInt(4); i > 0; i--) {
            Vec3 next = airPoint(at);
            if (next == null) continue;
            points.add(next);
            at = next;
        }
        takeOff(points, null);
    }

    /** Vuelo por los puntos dados hasta posarse en {@code landing} (null: que lo busque al llegar). */
    public void takeOff(List<Vec3> points, Vec3 landing) {
        // Si le pilla comiendo, suelta la semilla.
        if (!level().isClientSide && !getMainHandItem().isEmpty()) {
            spawnAtLocation(getMainHandItem().copy());
            hold(ItemStack.EMPTY);
        }
        seed = null;
        playSound(Voley.CROW_FLAP, 0.4f, 1f);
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

    private void setDown() {
        setState(GROUND);
        setNoGravity(false);
        route.clear();
        perch = null;
        rest = 100 + random.nextInt(220);
        Vec3 v = getDeltaMovement();
        setDeltaMovement(v.x * 0.3, Math.min(v.y, 0), v.z * 0.3);
    }

    private boolean busy() {
        return seed != null || eating > 0;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (level().getGameTime() >= nextScan) scanPumpkins();
        if (airborne()) {
            fly();
            return;
        }
        if (nearPumpkin(position())) {
            flee();
            return;
        }
        boolean scared = tickCount % 5 == 0 && level().getNearestPlayer(getX(), getY(), getZ(), 3.5,
                EntitySelector.NO_CREATIVE_OR_SPECTATOR.and(p -> !p.isShiftKeyDown())) != null;
        if (scared || isInWater() || (!onGround() && fallDistance > 1.5f)) {
            takeOff();
            return;
        }
        if (eating > 0) {
            eat();
            return;
        }
        if (!getMainHandItem().isEmpty()) hold(getMainHandItem());   // recién cargado con una semilla en el pico
        if (seed != null && !wanted(seed)) seed = null;
        if (seed == null && tickCount % 10 == 0) {
            seed = findSeed();
            seedTime = 0;
        }
        if (seed != null) {
            fetch();
        } else if (--rest <= 0) {
            takeOff();
        }
    }

    // ---------- Semillas ----------

    private boolean wanted(ItemEntity item) {
        return item.isAlive() && item.getItem().is(ItemTags.CHICKEN_FOOD) && distanceToSqr(item) < 24 * 24
                && !nearPumpkin(item.position());
    }

    private ItemEntity findSeed() {
        ItemEntity best = null;
        for (ItemEntity item : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(12, 6, 12),
                e -> wanted(e) && e.onGround())) {
            if (clear(position(), item.position().add(0, 0.3, 0)) && (best == null || distanceToSqr(item) < distanceToSqr(best))) {
                best = item;
            }
        }
        return best;
    }

    /** Va a por la semilla: a saltitos si está cerca, volando si está lejos o no hay forma de llegar andando. */
    private void fetch() {
        double flat = Math.hypot(seed.getX() - getX(), seed.getZ() - getZ());
        double dy = Math.abs(seed.getY() - getY());
        seedTime++;
        if (flat < 0.7 && dy < 1) {
            ItemStack stack = seed.getItem().copy();
            ItemStack one = stack.split(1);
            if (stack.isEmpty()) seed.discard();
            else seed.setItem(stack);
            seed = null;
            getNavigation().stop();
            hold(one);
        } else if (flat > 7 || dy > 1.5 || seedTime > 80) {
            Vec3 spot = seed.position();
            seedTime = 0;
            takeOff(List.of(), spot);
        } else {
            getLookControl().setLookAt(seed);
            if (flat < 1.2) getMoveControl().setWantedPosition(seed.getX(), seed.getY(), seed.getZ(), 0.8);
            else if (seedTime % 10 == 1) getNavigation().moveTo(seed.getX(), seed.getY(), seed.getZ(), 1.2);
        }
    }

    private void eat() {
        getNavigation().stop();
        ItemStack food = getMainHandItem();
        if (--eating <= 0) {
            hold(ItemStack.EMPTY);
            heal(1);
        } else if (eating % 8 == 0) {
            playSound(SoundEvents.PARROT_EAT, 0.6f, 1.1f + random.nextFloat() * 0.2f);
            ((ServerLevel) level()).sendParticles(new ItemParticleOption(ParticleTypes.ITEM, food),
                    getX(), getY() + 0.15, getZ(), 3, 0.1, 0.05, 0.1, 0.02);
        }
    }

    // ---------- Calabazas ----------

    private static boolean isPumpkin(BlockState state) {
        return state.is(Blocks.CARVED_PUMPKIN) || state.is(Blocks.JACK_O_LANTERN);
    }

    /** Apunta las calabazas talladas de alrededor. Las secciones sin ninguna en su paleta se saltan enteras. */
    private void scanPumpkins() {
        nextScan = level().getGameTime() + 20;
        pumpkins.clear();
        BlockPos at = blockPosition();
        ServerChunkCache chunks = ((ServerLevel) level()).getChunkSource();
        for (int cx = (at.getX() - 28) >> 4; cx <= (at.getX() + 28) >> 4; cx++) {
            for (int cz = (at.getZ() - 28) >> 4; cz <= (at.getZ() + 28) >> 4; cz++) {
                LevelChunk chunk = chunks.getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (int sy = SectionPos.blockToSectionCoord(at.getY() - 20); sy <= SectionPos.blockToSectionCoord(at.getY() + 20); sy++) {
                    int index = chunk.getSectionIndexFromSectionY(sy);
                    if (index < 0 || index >= chunk.getSectionsCount()) continue;
                    LevelChunkSection section = chunk.getSection(index);
                    if (section.hasOnlyAir() || !section.maybeHas(Crow::isPumpkin)) continue;
                    for (int i = 0; i < 4096; i++) {
                        int x = i & 15, z = (i >> 4) & 15, y = i >> 8;
                        if (isPumpkin(section.getBlockState(x, y, z))) {
                            pumpkins.add(new Vec3((cx << 4) + x + 0.5, (sy << 4) + y + 0.5, (cz << 4) + z + 0.5));
                        }
                    }
                }
            }
        }
    }

    public boolean nearPumpkin(Vec3 point) {
        for (Vec3 p : pumpkins) {
            if (p.distanceToSqr(point) < SCARE_RADIUS * SCARE_RADIUS) return true;
        }
        return false;
    }

    /** ¿El tramo recto entre los dos puntos se mete en la zona de alguna calabaza? */
    private boolean crossesPumpkin(Vec3 from, Vec3 to) {
        Vec3 line = to.subtract(from);
        for (Vec3 p : pumpkins) {
            double t = Mth.clamp(p.subtract(from).dot(line) / Math.max(line.lengthSqr(), 1e-4), 0, 1);
            if (from.add(line.scale(t)).distanceToSqr(p) < SCARE_RADIUS * SCARE_RADIUS) return true;
        }
        return false;
    }

    /** Dentro de la zona: sale volando en dirección contraria a la calabaza más cercana. */
    private void flee() {
        Vec3 worst = pumpkins.stream().min(Comparator.comparingDouble(p -> p.distanceToSqr(position()))).orElse(position());
        double away = Math.atan2(getZ() - worst.z, getX() - worst.x);
        for (int i = 0; i < 24; i++) {
            double angle = away + (random.nextDouble() - 0.5) * (0.3 + i * 0.25);
            double radius = SCARE_RADIUS + 3 + random.nextDouble() * 5;
            double x = worst.x + Math.cos(angle) * radius;
            double z = worst.z + Math.sin(angle) * radius;
            if (!level().hasChunkAt(BlockPos.containing(x, getY(), z))) continue;
            Vec3 spot = new Vec3(x, level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)), z);
            if (nearPumpkin(spot) || Math.abs(spot.y - getY()) > 12) continue;
            Vec3 middle = position().add(spot).scale(0.5).add(0, 3, 0);
            takeOff(clear(position(), middle) ? List.of(middle) : List.of(), spot);
            return;
        }
        takeOff();
    }

    private void fly() {
        airTime++;
        legTime++;
        fallDistance = 0;
        // Una calabaza puesta en pleno vuelo anula lo que caiga dentro de su zona.
        route.removeIf(this::nearPumpkin);
        if (perch != null && nearPumpkin(perch)) perch = null;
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
        float want = flat > 0.3 ? (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f : getYRot();
        float yaw = Mth.approachDegrees(getYRot(), want, flat < 3 ? 14f : 6f);
        double speed = landing ? Mth.clamp(flat * 0.07, 0.05, CRUISE) : CRUISE;
        Vec3 v = getDeltaMovement();
        double forward = v.horizontalDistance();
        forward += (speed - forward) * 0.15;
        double up = v.y + (Mth.clamp(dy * 0.1, -0.16, 0.18) - v.y) * 0.18;
        if (horizontalCollision) up = 0.2;
        if (isInWater()) up = 0.25;
        float rad = yaw * Mth.DEG_TO_RAD;
        setDeltaMovement(-Mth.sin(rad) * forward, up, Mth.cos(rad) * forward);
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
        setState(landing && flat < 1.5 ? LANDING : FLYING);
        if (airTime % (landing && flat < 1.5 ? 5 : 8) == 0 && up > -0.03) playSound(Voley.CROW_FLAP, 0.25f, 0.9f + random.nextFloat() * 0.2f);

        if (!landing) {
            if (position().distanceTo(target) < 1.5 || legTime > 120 || (horizontalCollision && legTime > 10)) {
                route.pollFirst();
                legTime = 0;
            }
        } else if (airTime > 10 && (onGround() || (flat < 0.35 && Math.abs(target.y - getY()) < 0.35))) {
            setDown();
        } else if (legTime > 200) {
            setDown();
        }
    }

    /** Un punto despejado del aire a unos 6-14 bloques, unos bloques por encima del terreno. */
    private Vec3 airPoint(Vec3 from) {
        for (int i = 0; i < 20; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double radius = 6 + random.nextDouble() * 8;
            double x = from.x + Math.cos(angle) * radius;
            double z = from.z + Math.sin(angle) * radius;
            if (!level().hasChunkAt(BlockPos.containing(x, from.y, z))) continue;
            double ground = level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
            double y = Mth.clamp(ground + 3 + random.nextDouble() * 5, from.y - 6, from.y + 6);
            Vec3 point = new Vec3(x, y, z);
            if (nearPumpkin(point) || (!nearPumpkin(from) && crossesPumpkin(from, point))) continue;
            if (clear(from, point)) return point;
        }
        return null;
    }

    /** Sitio donde posarse: lo más alto de una columna cercana (suelo, tejado o copa de árbol), a la vista. */
    private Vec3 findPerch(Vec3 from) {
        for (int i = 0; i < 16; i++) {
            int x = Mth.floor(from.x) + random.nextInt(17) - 8;
            int z = Mth.floor(from.z) + random.nextInt(17) - 8;
            if (!level().hasChunkAt(BlockPos.containing(x, from.y, z))) continue;
            int y = level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            if (Math.abs(y - from.y) > 12 || !level().getFluidState(new BlockPos(x, y - 1, z)).isEmpty()) continue;
            Vec3 spot = new Vec3(x + 0.5, y, z + 0.5);
            if (nearPumpkin(spot) || (!nearPumpkin(from) && crossesPumpkin(from, spot))) continue;
            if (level().noCollision(this, getBoundingBox().move(spot.subtract(position()))) && clear(from, spot.add(0, 0.5, 0))) {
                return spot;
            }
        }
        // Bajo techo: el primer suelo que haya debajo.
        BlockPos.MutableBlockPos pos = BlockPos.containing(from).mutable();
        for (int i = 0; i < 24; i++, pos.move(0, -1, 0)) {
            if (!level().getBlockState(pos.below()).blocksMotion()) continue;
            Vec3 floor = new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            return nearPumpkin(floor) ? null : floor;
        }
        return null;
    }

    private boolean clear(Vec3 from, Vec3 to) {
        return level().clip(new ClipContext(from.add(0, 0.2, 0), to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this))
                .getType() == HitResult.Type.MISS;
    }

    @Override
    public void travel(Vec3 input) {
        if (airborne() && !level().isClientSide) {
            move(MoverType.SELF, getDeltaMovement());
            return;
        }
        super.travel(input);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) animate();
    }

    private void animate() {
        double dx = getX() - xo;
        double dy = getY() - yo;
        double dz = getZ() - zo;
        boolean air = airborne();
        float wantBank = air ? Mth.clamp(Mth.wrapDegrees(yBodyRot - yBodyRotO) * 6f, -40f, 40f) : 0f;
        float wantClimb = air ? Mth.clamp((float) Math.toDegrees(Math.atan2(dy, Math.max(Math.hypot(dx, dz), 0.1))), -30f, 35f) : 0f;
        oBank = bank;
        bank += (wantBank - bank) * 0.2f;
        oClimb = climb;
        climb += (wantClimb - climb) * 0.2f;
        float amp = 0f;
        float speed = 0.8f;
        if (state() == LANDING) {
            amp = 1.15f;
            speed = 1.3f;
        } else if (air) {
            // Subiendo bate sin parar; en llano alterna aleteos y planeo.
            boolean climbing = dy > 0.03;
            amp = climbing || (tickCount + getId() * 7) % 44 < 26 ? 1f : 0f;
            speed = climbing ? 1.1f : 0.8f;
        }
        oFlapAmp = flapAmp;
        flapAmp += (amp - flapAmp) * 0.25f;
        oFlapPhase = flapPhase;
        if (air) flapPhase += speed;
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
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && !airborne() && isAlive() && !isNoAi()) takeOff();
        return hurt;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Voley.CROW_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Voley.CROW_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Voley.CROW_DEATH;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected float getSoundVolume() {
        return 0.7f;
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
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // Si se guardó en pleno vuelo, que no se quede flotando.
        setNoGravity(false);
    }
}
