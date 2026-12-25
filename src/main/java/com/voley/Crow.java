package com.voley;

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
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Cuervo: en el suelo camina a saltitos y picotea; cada cierto tiempo (o si se asusta) echa a volar, recorre unos
 * cuantos puntos del aire trazando curvas y baja planeando hasta posarse en otro sitio. Recoge semillas del suelo y
 * se las come. Algunos llevan algo brillante en el pico (también lo recogen del suelo) y lo sueltan al coger una semilla.
 * Al manso, agachado y con la mano vacía, se le sube a los hombros o a la cabeza. Con pipas de calabaza
 * dadas en la mano se domestica: sigue a su dueño y con la mano vacía se le manda quedarse. No se acerca a menos de {@link #SCARE_RADIUS} bloques de una calabaza tallada.
 */
public class Crow extends FlyingBird {
    private static final EntityDataAccessor<Boolean> EATING = SynchedEntityData.defineId(Crow.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> WHITE = SynchedEntityData.defineId(Crow.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> TAMED = SynchedEntityData.defineId(Crow.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> LOOT = SynchedEntityData.defineId(Crow.class, EntityDataSerializers.ITEM_STACK);
    /** Jugador en el que va posado (id de entidad; -1: en ninguno) y sitio: 0 hombro izquierdo, 1 derecho, 2 cabeza. */
    private static final EntityDataAccessor<Integer> PERCH_ON = SynchedEntityData.defineId(Crow.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> PERCH_SLOT = SynchedEntityData.defineId(Crow.class, EntityDataSerializers.BYTE);
    private static final int PERCH_SLOTS = 3;
    /** Ticks sin coger brillantes del suelo después de soltar uno. */
    private static final int SHINY_REST = 600;
    /** Probabilidad de nacer con algo brillante en el pico. */
    public static final float LOOT_CHANCE = 0.2f;
    /** Un cuervo de cada mil nace blanco. */
    public static final float WHITE_CHANCE = 0.001f;
    private static final Flight FLIGHT = new Flight(0.26, 6f, 14f, 1.5, 120, 900, 0.18, 0.16, 6f, 40f);
    public static final double SCARE_RADIUS = 12;
    private static final int EAT_TICKS = 40;
    private static final double FLOCK_RADIUS = 16;

    // Comida y espantapájaros (servidor).
    private ItemEntity seed;
    private int seedTime;
    private int eating;
    private final List<Vec3> pumpkins = new ArrayList<>();
    private long nextScan;

    private long noShinyUntil;

    // Doma (servidor).
    private UUID owner;
    private boolean sitting;

    public Crow(EntityType<? extends Crow> type, Level level) {
        super(type, level);
        // La semilla que lleve en el pico se cae siempre si muere.
        setDropChance(EquipmentSlot.MAINHAND, 2f);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(EATING, false);
        builder.define(WHITE, false);
        builder.define(TAMED, false);
        builder.define(LOOT, ItemStack.EMPTY);
        builder.define(PERCH_ON, -1);
        builder.define(PERCH_SLOT, (byte) 0);
    }

    public boolean isWhite() {
        return entityData.get(WHITE);
    }

    public void setWhite(boolean white) {
        entityData.set(WHITE, white);
    }

    public static boolean rollsWhite(RandomSource random) {
        return random.nextFloat() < WHITE_CHANCE;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
            SpawnGroupData data) {
        setWhite(rollsWhite(level.getRandom()));
        if (level.getRandom().nextFloat() < LOOT_CHANCE) setLoot(rollLoot(level.getRandom(), level().registryAccess()));
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("White", isWhite());
        if (!loot().isEmpty()) tag.put("Loot", loot().save(level().registryAccess()));
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putBoolean("Sitting", sitting);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setWhite(tag.getBoolean("White"));
        setLoot(tag.contains("Loot") ? ItemStack.parseOptional(level().registryAccess(), tag.getCompound("Loot")) : ItemStack.EMPTY);
        if (tag.hasUUID("Owner")) tame(tag.getUUID("Owner"));
        sitting = tag.getBoolean("Sitting");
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

    private static boolean offersSeeds(Entity entity) {
        return entity instanceof LivingEntity living && living.isHolding(Items.PUMPKIN_SEEDS);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isTamed() && stack.is(Items.PUMPKIN_SEEDS)) {
            if (!level().isClientSide) {
                stack.consume(1, player);
                // Como los loros o los lobos: no siempre a la primera.
                boolean success = random.nextInt(3) == 0;
                if (success) tame(player.getUUID());
                playSound(SoundEvents.PARROT_EAT, 0.6f, 1.2f);
                ((ServerLevel) level()).sendParticles(success ? ParticleTypes.HEART : ParticleTypes.SMOKE,
                        getX(), getY() + 0.5, getZ(), 7, 0.25, 0.2, 0.25, 0.02);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isTamed() && hand == InteractionHand.MAIN_HAND && stack.isEmpty()) {
            if (!level().isClientSide && player.getUUID().equals(owner)) {
                // Agachado se sube al hombro; si no, se le manda quedarse o seguir.
                if (player.isShiftKeyDown()) {
                    perchOn(player);
                    return InteractionResult.CONSUME;
                }
                sitting = !sitting;
                getNavigation().stop();
                player.displayClientMessage(Component.translatable(sitting ? "entity.voley.crow.sit" : "entity.voley.crow.follow"), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide) {
            sitting = false;
            if (perched()) getDown();
        }
        return super.hurt(source, amount);
    }

    // ---------- Hombros y cabeza ----------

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

    /** Los cuervos que lleva encima un jugador. */
    public static List<Crow> riding(Player player) {
        return player.level().getEntitiesOfClass(Crow.class, player.getBoundingBox().inflate(4),
                c -> c.isAlive() && c.perchedOn() == player.getId());
    }

    /** Sube al primer sitio libre: hombro izquierdo, derecho y, con los dos llenos, la cabeza. */
    private void perchOn(Player player) {
        List<Crow> others = riding(player);
        for (int slot = 0; slot < PERCH_SLOTS; slot++) {
            int free = slot;
            if (others.stream().anyMatch(c -> c.perchSlot() == free)) continue;
            getNavigation().stop();
            seed = null;
            sitting = false;
            if (!getMainHandItem().isEmpty()) {
                spawnAtLocation(getMainHandItem().copy());
                hold(ItemStack.EMPTY);
            }
            setState(GROUND);
            entityData.set(PERCH_SLOT, (byte) slot);
            entityData.set(PERCH_ON, player.getId());
            setNoGravity(true);
            followHost(player);
            playSound(Voley.CROW_FLAP, 0.4f, 1.1f);
            return;
        }
    }

    /** Baja al suelo junto a quien lo llevaba. */
    public void getDown() {
        Entity host = level().getEntity(perchedOn());
        entityData.set(PERCH_ON, -1);
        noPhysics = false;
        setNoGravity(false);
        setDeltaMovement(Vec3.ZERO);
        if (host != null && host.level() == level()) {
            Vec3 side = right(host.getYRot()).scale(perchSlot() == 0 ? -0.8 : 0.8);
            Vec3 spot = host.position().add(side);
            if (!level().noCollision(this, getBoundingBox().move(spot.subtract(position())))) spot = host.position();
            setPos(spot.x, spot.y, spot.z);
        }
        rest = nextRest();
    }

    private static Vec3 right(float yaw) {
        float rad = yaw * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.cos(rad), 0, -Mth.sin(rad));
    }

    private float perchYaw(Player host, float partial) {
        return perchSlot() == 2 ? Mth.rotLerp(partial, host.yHeadRotO, host.yHeadRot)
                : Mth.rotLerp(partial, host.yBodyRotO, host.yBodyRot);
    }

    /** Punto donde van las patas: encima del hombro o de la cabeza. */
    public Vec3 perchPoint(Player host, float partial) {
        boolean low = host.isCrouching();
        double size = host.getScale();
        Vec3 at = host.getPosition(partial);
        if (perchSlot() == 2) return at.add(0, (low ? 1.55 : 1.87) * size, 0);
        double side = (perchSlot() == 0 ? -0.39 : 0.39) * size;
        return at.add(right(perchYaw(host, partial)).scale(side)).add(0, (low ? 1.18 : 1.41) * size, 0);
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
    public void tick() {
        super.tick();
        if (!perched()) {
            if (level().isClientSide) noPhysics = false;
            return;
        }
        Player host = level().getEntity(perchedOn()) instanceof Player player ? player : null;
        if (!level().isClientSide && (host == null || !host.isAlive() || host.isSpectator() || host.isInWater()
                || host.isFallFlying() || host.isSleeping())) {
            getDown();
        } else if (host != null) {
            followHost(host);
        }
    }

    @Override
    public void travel(Vec3 input) {
        if (!perched()) super.travel(input);
    }

    @Override
    public boolean isPickable() {
        return !perched() && super.isPickable();
    }

    @Override
    public boolean isPushable() {
        return !perched() && super.isPushable();
    }

    @Override
    protected void doPush(Entity entity) {
        if (!perched()) super.doPush(entity);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return (perched() && source.is(DamageTypes.IN_WALL)) || super.isInvulnerableTo(source);
    }

    /** El cuervo manso vuela hasta su dueño cuando se le aleja; si está muy lejos, aparece a su lado. */
    private boolean follow() {
        if (owner == null || tickCount % 10 != 0) return false;
        Player player = level().getPlayerByUUID(owner);
        if (player == null || player.isSpectator() || distanceToSqr(player) < 10 * 10) return false;
        Vec3 spot = spotNear(player.position());
        if (distanceToSqr(player) > 32 * 32) {
            getNavigation().stop();
            moveTo(spot.x, spot.y, spot.z, getYRot(), 0);
        } else {
            seed = null;
            takeOff(List.of(), spot);
        }
        return true;
    }

    // ---------- Brillantes ----------

    public ItemStack loot() {
        return entityData.get(LOOT);
    }

    public void setLoot(ItemStack stack) {
        entityData.set(LOOT, stack);
    }

    private void dropLoot() {
        if (loot().isEmpty()) return;
        spawnAtLocation(loot().copy());
        setLoot(ItemStack.EMPTY);
        // Que no vuelva a cogerlo enseguida.
        noShinyUntil = level().getGameTime() + SHINY_REST;
    }

    public static boolean isShiny(ItemStack stack) {
        return stack.is(Items.GOLD_NUGGET) || stack.is(Items.IRON_NUGGET) || stack.is(Items.COPPER_INGOT)
                || stack.is(Items.GOLD_INGOT) || stack.is(Items.EMERALD) || stack.is(Items.DIAMOND)
                || stack.is(Items.ENCHANTED_BOOK);
    }

    /** Algo brillante, de lo más corriente a lo más raro. */
    public static ItemStack rollLoot(RandomSource random, HolderLookup.Provider registries) {
        int roll = random.nextInt(100);
        if (roll < 25) return new ItemStack(Items.GOLD_NUGGET);
        if (roll < 50) return new ItemStack(Items.IRON_NUGGET);
        if (roll < 72) return new ItemStack(Items.COPPER_INGOT);
        if (roll < 87) return new ItemStack(Items.GOLD_INGOT);
        if (roll < 97) return new ItemStack(Items.EMERALD);
        if (roll < 99) return new ItemStack(Items.DIAMOND);
        var all = registries.lookupOrThrow(Registries.ENCHANTMENT).listElements().toList();
        var pick = all.get(random.nextInt(all.size()));
        return EnchantedBookItem.createForEnchantment(
                new EnchantmentInstance(pick, 1 + random.nextInt(pick.value().getMaxLevel())));
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        dropLoot();
    }

    @Override
    protected Flight flight() {
        return FLIGHT;
    }

    @Override
    protected int nextRest() {
        return 100 + random.nextInt(220);
    }

    @Override
    protected boolean forbidden(Vec3 point) {
        return nearPumpkin(point);
    }

    @Override
    protected boolean forbiddenPath(Vec3 from, Vec3 to) {
        return crossesPumpkin(from, to);
    }

    @Override
    protected float flapAmplitude(double dy) {
        if (state() == LANDING) return 1.15f;
        // Subiendo bate sin parar; en llano alterna aleteos y planeo.
        return dy > 0.03 || (tickCount + getId() * 7) % 44 < 26 ? 1f : 0f;
    }

    @Override
    protected float flapSpeed(double dy) {
        return state() == LANDING ? 1.3f : dy > 0.03 ? 1.1f : 0.8f;
    }

    @Override
    protected void flapNoise(boolean braking, double up) {
        if (airTime % (braking ? 5 : 8) == 0 && up > -0.03) playSound(Voley.CROW_FLAP, 0.25f, 0.9f + random.nextFloat() * 0.2f);
    }

    @Override
    protected void leaveGround() {
        // Si le pilla comiendo, suelta la semilla.
        if (!level().isClientSide && !getMainHandItem().isEmpty()) {
            spawnAtLocation(getMainHandItem().copy());
            hold(ItemStack.EMPTY);
        }
        seed = null;
        playSound(Voley.CROW_FLAP, 0.4f, 1f);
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
        addGroundGoals(1.0);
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
        flockTakeOff(points, null);
    }

    /** Despega llevándose a los cuervos posados de alrededor: misma ruta, cada uno a un lado, y bajan juntos. */
    private void flockTakeOff(List<Vec3> points, Vec3 landing) {
        List<Crow> flock = level().getEntitiesOfClass(Crow.class, getBoundingBox().inflate(FLOCK_RADIUS, 6, FLOCK_RADIUS),
                c -> c != this && c.isAlive() && !c.airborne() && !c.isNoAi() && c.eating == 0 && !c.sitting && !c.perched()
                        && Objects.equals(c.owner, owner));
        if (landing == null && !flock.isEmpty()) landing = findPerch(points.isEmpty() ? position() : points.get(points.size() - 1));
        for (Crow mate : flock) {
            Vec3 side = new Vec3(random.nextDouble() * 3 - 1.5, random.nextDouble() - 0.5, random.nextDouble() * 3 - 1.5);
            List<Vec3> own = new ArrayList<>();
            Vec3 at = mate.position();
            for (Vec3 point : points) {
                Vec3 beside = point.add(side);
                own.add(clear(at, beside) && !forbidden(beside) ? beside : point);
                at = point;
            }
            mate.takeOff(own, landing == null ? null : mate.spotNear(landing));
        }
        takeOff(points, landing);
    }

    /** Un hueco en el suelo junto al sitio elegido, para que la manada no se amontone. */
    private Vec3 spotNear(Vec3 center) {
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

    @Override
    protected boolean busy() {
        return seed != null || eating > 0 || sitting || perched();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (perched()) return;
        if (level().getGameTime() >= nextScan) scanPumpkins();
        if (airborne()) {
            fly();
            return;
        }
        if (nearPumpkin(position())) {
            flee();
            return;
        }
        // No huye de quien le ofrece pipas, ni el manso de nadie.
        boolean scared = owner == null && tickCount % 5 == 0 && level().getNearestPlayer(getX(), getY(), getZ(), 3.5,
                EntitySelector.NO_CREATIVE_OR_SPECTATOR.and(p -> !p.isShiftKeyDown() && !offersSeeds(p))) != null;
        if (scared || isInWater() || (!onGround() && fallDistance > 1.5f)) {
            takeOff();
            return;
        }
        if (eating > 0) {
            eat();
            return;
        }
        if (!getMainHandItem().isEmpty()) hold(getMainHandItem());   // recién cargado con una semilla en el pico
        if (sitting) {
            getNavigation().stop();
            return;
        }
        if (follow()) return;
        if (seed != null && !wanted(seed)) seed = null;
        if (seed == null && tickCount % 10 == 0) {
            seed = findSeed();
            seedTime = 0;
        }
        if (seed != null) {
            fetch();
        } else if (owner == null && --rest <= 0
                && level().getNearestPlayer(getX(), getY(), getZ(), 8, Crow::offersSeeds) == null) {
            takeOff();
        }
    }

    // ---------- Semillas ----------

    private boolean wanted(ItemEntity item) {
        return item.isAlive() && (isFood(item) || wantsShiny(item)) && distanceToSqr(item) < 24 * 24
                && !nearPumpkin(item.position());
    }

    private static boolean isFood(ItemEntity item) {
        return item.getItem().is(ItemTags.CHICKEN_FOOD);
    }

    /** Coge brillantes del suelo como los zorros: con el pico libre y si los mobs pueden recoger cosas. */
    private boolean wantsShiny(ItemEntity item) {
        return loot().isEmpty() && level().getGameTime() >= noShinyUntil && !item.hasPickUpDelay()
                && isShiny(item.getItem()) && level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    private ItemEntity findSeed() {
        ItemEntity best = null;
        for (ItemEntity item : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(12, 6, 12),
                e -> wanted(e) && e.onGround())) {
            // La comida va antes que lo brillante.
            boolean better = best == null || (isFood(item) != isFood(best) ? isFood(item)
                    : distanceToSqr(item) < distanceToSqr(best));
            if (better && clear(position(), item.position().add(0, 0.3, 0))) {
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
            boolean food = isFood(seed);
            ItemStack stack = seed.getItem().copy();
            ItemStack one = stack.split(1);
            if (stack.isEmpty()) seed.discard();
            else seed.setItem(stack);
            seed = null;
            getNavigation().stop();
            if (food) {
                // Suelta lo que brillaba para coger la semilla.
                dropLoot();
                hold(one);
            } else {
                setLoot(one);
                playSound(SoundEvents.ITEM_PICKUP, 0.4f, 1.4f);
            }
        } else if (flat > 7 || dy > 1.5 || seedTime > 80) {
            Vec3 spot = seed.position();
            seedTime = 0;
            flockTakeOff(List.of(), spot);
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

    /** Un punto despejado del aire a unos 6-14 bloques, unos bloques por encima del terreno. */
    private Vec3 airPoint(Vec3 from) {
        for (int i = 0; i < 20; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double radius = 6 + random.nextDouble() * 8;
            double x = from.x + Math.cos(angle) * radius;
            double z = from.z + Math.sin(angle) * radius;
            if (!loaded(x, z)) continue;
            double ground = surface(x, z);
            double y = Mth.clamp(ground + 3 + random.nextDouble() * 5, from.y - 6, from.y + 6);
            Vec3 point = new Vec3(x, y, z);
            if (nearPumpkin(point) || (!nearPumpkin(from) && crossesPumpkin(from, point))) continue;
            if (clear(from, point)) return point;
        }
        return null;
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
}
