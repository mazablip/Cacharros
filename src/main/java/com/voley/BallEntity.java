package com.voley;

import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Pelota de vóley: física propia (rebota, rueda, choca con la red) y se juega a golpes. */
public class BallEntity extends Entity {
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(BallEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STRIPE_A = SynchedEntityData.defineId(BallEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STRIPE_B = SynchedEntityData.defineId(BallEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STRIPE_C = SynchedEntityData.defineId(BallEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PATTERN = SynchedEntityData.defineId(BallEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FIRE = SynchedEntityData.defineId(BallEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SIZE = SynchedEntityData.defineId(BallEntity.class, EntityDataSerializers.INT);
    /** Cabeza de jugador con la que se dibuja (vacío: pelota normal). Se sincroniza como objeto. */
    private static final EntityDataAccessor<ItemStack> HEAD = SynchedEntityData.defineId(BallEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final double GRAVITY = 0.045;
    /** Diámetro (y hitbox) de cada nivel del inflador. */
    public static final float[] SIZES = {0.4f, 0.55f, 0.7f, 0.85f, 1.0f};

    /** Ajustes de física (ver BallTune) y último tipo de golpe: 0 = saque/golpe normal, 1 = remate. */
    private int[] tune = BallTune.DEFAULT.toArray();
    private int mode;

    private int touches;
    private UUID lastHitter;
    private int hitCooldown;

    // Giro visual (solo cliente) y suavizado de posición.
    public float spinX;
    public float spinZ;
    public float spinXo;
    public float spinZo;
    private double lx;
    private double ly;
    private double lz;
    private int lerpSteps;

    public BallEntity(EntityType<? extends BallEntity> type, Level level) {
        super(type, level);
    }

    /** Diseño fijo (0 Classic, 1 Tournament, 2 playa); la básica usa franjas. */
    public int design() {
        return entityData.get(VARIANT);
    }

    public void setDesign(int design) {
        entityData.set(VARIANT, design);
    }

    public int sizeLevel() {
        return entityData.get(SIZE);
    }

    public float diameter() {
        return SIZES[Mth.clamp(sizeLevel(), 0, SIZES.length - 1)];
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float d = diameter();
        return EntityDimensions.scalable(d, d);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == SIZE) refreshDimensions();
    }

    /** Cambia el tamaño y, si la nueva caja queda dentro de un bloque, la aparta. */
    public void setSizeLevel(int level) {
        entityData.set(SIZE, Mth.clamp(level, 0, SIZES.length - 1));
        refreshDimensions();
        if (level().isClientSide || level().noCollision(this, getBoundingBox())) return;
        double[][] tries = {{0, 1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}};
        Vec3 origin = position();
        for (double[] dir : tries) {
            for (int k = 1; k <= 8; k++) {
                setPos(origin.x + dir[0] * 0.1 * k, origin.y + dir[1] * 0.1 * k, origin.z + dir[2] * 0.1 * k);
                if (level().noCollision(this, getBoundingBox())) return;
            }
        }
        setPos(origin.x, origin.y, origin.z);
    }

    /** Una pelota personalizada tiene colores de franja propios (-1 = diseño fijo). */
    public boolean isCustom() {
        return entityData.get(STRIPE_A) != -1;
    }

    public int stripe(int i) {
        return entityData.get(i == 0 ? STRIPE_A : i == 1 ? STRIPE_B : STRIPE_C);
    }

    public void setStripes(BallStripes stripes) {
        entityData.set(STRIPE_A, stripes.a());
        entityData.set(STRIPE_B, stripes.b());
        entityData.set(STRIPE_C, stripes.c());
    }

    /** Nivel de "Racha ardiente" de la pelota (0 = sin encantar). */
    private int rachaLevel;

    /** 0 = normal, 1 = arde (racha de 10 con nivel 1+), 2 = fuego azul (racha de 20 con nivel 2). */
    public int fire() {
        return entityData.get(FIRE);
    }

    public int pattern() {
        return entityData.get(PATTERN);
    }

    public void setPattern(int pattern) {
        entityData.set(PATTERN, pattern);
    }

    public int mode() {
        return mode;
    }

    public BallTune tune() {
        return BallTune.of(tune);
    }

    public void setTune(BallTune value) {
        tune = value.toArray();
    }

    /** Marca que la distingue de las demás cuando un delfín solo juega con ella. Viaja con el objeto. */
    private static final EntityDataAccessor<java.util.Optional<UUID>> MARK =
            SynchedEntityData.defineId(BallEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    public UUID mark() {
        return entityData.get(MARK).orElse(null);
    }

    /** La marca, creándola si no tenía. */
    public UUID ensureMark() {
        if (mark() == null) setMark(UUID.randomUUID());
        return mark();
    }

    private void setMark(UUID id) {
        entityData.set(MARK, java.util.Optional.ofNullable(id));
    }

    /** De qué jugador es la cabeza, o null si no tiene forma de cabeza. */
    public ResolvableProfile head() {
        return entityData.get(HEAD).get(DataComponents.PROFILE);
    }

    public void setHead(ResolvableProfile profile) {
        ItemStack stack = ItemStack.EMPTY;
        if (profile != null) {
            stack = new ItemStack(Items.PLAYER_HEAD);
            stack.set(DataComponents.PROFILE, profile);
        }
        entityData.set(HEAD, stack);
    }

    /** Copia diseño, franjas y ajustes desde el objeto. */
    public void apply(ItemStack stack) {
        if (!(stack.getItem() instanceof BallItem item)) return;
        if (item.isBasic()) {
            setStripes(stack.getOrDefault(Voley.STRIPES, BallStripes.DEFAULT));
            setPattern(stack.getOrDefault(Voley.PATTERN, 0));
        } else setDesign(item.design());
        setHead(item.isBasic() ? stack.get(DataComponents.PROFILE) : null);
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag extra = data == null ? new CompoundTag() : data.copyTag();
        setMark(extra.hasUUID("BallMark") ? extra.getUUID("BallMark") : null);
        setTune(stack.getOrDefault(Voley.TUNE, item.baseTune()));
        try {
            rachaLevel = net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(Voley.rachaHolder(level().registryAccess()), stack);
        } catch (RuntimeException e) {
            rachaLevel = 0;
        }
        setSizeLevel(stack.getOrDefault(Voley.SIZE, 0));
    }

    /** El objeto que se recoge: conserva franjas y ajustes. */
    public ItemStack toStack() {
        ItemStack stack = new ItemStack(isCustom() ? Voley.BALL_BASIC : Voley.DESIGNS[Mth.clamp(design(), 0, Voley.DESIGNS.length - 1)]);
        if (isCustom()) stack.set(Voley.STRIPES, new BallStripes(stripe(0), stripe(1), stripe(2)));
        if (isCustom()) BallPatterns.set(stack, pattern());
        if (head() != null) stack.set(DataComponents.PROFILE, head());
        UUID mark = mark();
        if (mark != null) CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putUUID("BallMark", mark));
        if (rachaLevel > 0) {
            try {
                int lvl = rachaLevel;
                var holder = Voley.rachaHolder(level().registryAccess());
                net.minecraft.world.item.enchantment.EnchantmentHelper.updateEnchantments(stack, m -> m.set(holder, lvl));
            } catch (RuntimeException ignored) {
                // sin datos del encantamiento: se devuelve sin encantar
            }
        }
        stack.set(Voley.TUNE, tune());
        if (sizeLevel() > 0) stack.set(Voley.SIZE, sizeLevel());
        return stack;
    }

    private double param(int param) {
        return tune[BallTune.index(mode, param)];
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(VARIANT, 0);
        builder.define(SIZE, 0);
        builder.define(FIRE, 0);
        builder.define(PATTERN, 0);
        builder.define(STRIPE_A, -1);
        builder.define(STRIPE_B, -1);
        builder.define(STRIPE_C, -1);
        builder.define(HEAD, ItemStack.EMPTY);
        builder.define(MARK, java.util.Optional.empty());
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public ItemStack getPickResult() {
        return toStack();
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lx = x;
        ly = y;
        lz = z;
        lerpSteps = 2;
    }

    /** Los jugadores y mobs que chocan con ella la empujan un poco. */
    @Override
    public void push(Entity other) {
        if (level().isClientSide || other.isPassengerOfSameVehicle(this)) return;
        Vec3 away = position().subtract(other.position());
        Vec3 flat = new Vec3(away.x, 0, away.z);
        if (flat.lengthSqr() < 1e-6) return;
        Vec3 push = flat.normalize().scale(0.05).add(other.getDeltaMovement().multiply(0.35, 0, 0.35));
        setDeltaMovement(getDeltaMovement().add(push));
    }

    private AABB smallBox() {
        return EntityDimensions.scalable(SIZES[0], SIZES[0]).makeBoundingBox(position());
    }

    /**
     * El tamaño es solo visual y de hitbox: la física (colisiones, agua, red) se calcula siempre con la caja
     * normal, para que una pelota hinchada vuele y bote igual que una normal.
     */
    @Override
    public void tick() {
        boolean small = !level().isClientSide && sizeLevel() > 0;
        if (small) setBoundingBox(smallBox());
        try {
            physicsTick();
        } finally {
            if (small) setBoundingBox(getDimensions(getPose()).makeBoundingBox(position()));
        }
    }

    private void physicsTick() {
        super.tick();
        spinXo = spinX;
        spinZo = spinZ;
        if (level().isClientSide) {
            if (lerpSteps > 0) {
                setPos(getX() + (lx - getX()) / lerpSteps, getY() + (ly - getY()) / lerpSteps,
                        getZ() + (lz - getZ()) / lerpSteps);
                lerpSteps--;
            }
            // Rueda según lo que se ha movido.
            spinX += (float) ((getZ() - zo) * 90);
            spinZ -= (float) ((getX() - xo) * 90);
            int flame = entityData.get(FIRE);
            if (flame > 0) {
                float r = diameter() / 2;
                for (int i = 0; i < 2; i++) {
                    level().addParticle(flame == 2 ? net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME : net.minecraft.core.particles.ParticleTypes.FLAME,
                            getX() + (random.nextDouble() - 0.5) * r * 1.6, getY() + r + (random.nextDouble() - 0.5) * r * 1.6,
                            getZ() + (random.nextDouble() - 0.5) * r * 1.6, 0, 0.02, 0);
                }
                if (random.nextInt(6) == 0) {
                    level().addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE, getX(), getY() + r * 2, getZ(), 0, 0.03, 0);
                }
            }
            return;
        }
        int wanted = rachaLevel >= 2 && touches >= 20 ? 2 : rachaLevel >= 1 && touches >= 10 ? 1 : 0;
        if (entityData.get(FIRE) != wanted) entityData.set(FIRE, wanted);
        if (hitCooldown > 0) hitCooldown--;
        Vec3 v = getDeltaMovement();
        double weight = BallTune.gravity((int) param(BallTune.WEIGHT));
        if (!isNoGravity()) v = v.add(0, -GRAVITY * weight, 0);
        if (isInWater()) {
            v = v.multiply(0.85, 0.7, 0.85).add(0, 0.06, 0);
        } else if (onGround()) {
            double friction = BallTune.friction((int) param(BallTune.SLIDE));
            v = v.multiply(friction, 1, friction);
        } else {
            double drag = BallTune.sizeDrag(BallTune.drag((int) param(BallTune.AIR)), sizeLevel());
            v = v.multiply(drag, drag, drag);
        }
        if (onGround() && v.horizontalDistanceSqr() < 1e-4) v = new Vec3(0, v.y, 0);
        Vec3 pre = v;
        setDeltaMovement(v);
        if (sizeLevel() > 0) setBoundingBox(smallBox());
        move(MoverType.SELF, v);
        Vec3 post = getDeltaMovement();
        double nx = post.x;
        double ny = post.y;
        double nz = post.z;
        boolean bounced = false;
        if (horizontalCollision) {
            if (Math.abs(pre.x) > 1e-3 && post.x == 0) {
                nx = -pre.x * 0.75;
                bounced = true;
            }
            if (Math.abs(pre.z) > 1e-3 && post.z == 0) {
                nz = -pre.z * 0.75;
                bounced = true;
            }
        }
        if (verticalCollision) {
            if (pre.y < 0) {
                // Una pelota más pesada rebota menos.
                ny = -pre.y * BallTune.bounce(weight);
                if (ny < 0.07) ny = 0;
                if (pre.y < -0.12) bounced = true;
                if (pre.y < -0.2 && touches > 0) landed();
            } else {
                ny = -pre.y * 0.3;
            }
        }
        setDeltaMovement(nx, ny, nz);
        if (bounced) {
            double speed = Math.min(1, Math.sqrt(pre.lengthSqr()));
            playSound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), (float) (0.3 + speed * 0.7), 1.5f + level().random.nextFloat() * 0.2f);
        }
        if (getY() < level().getMinBuildHeight() - 10) {
            spawnAtLocation(getPickResult());
            discard();
        }
    }

    public int touches() {
        return touches;
    }

    /** Velocidad inicial para que la pelota caiga en target tras "ticks" ticks (con su gravedad y su freno). */
    private Vec3 launch(Vec3 target, int ticks, double maxUp) {
        double g = GRAVITY * BallTune.gravity((int) param(BallTune.WEIGHT));
        double drag = BallTune.drag((int) param(BallTune.AIR));
        double avg = drag >= 0.9999 ? 1 : (1 - Math.pow(drag, ticks)) / ((1 - drag) * ticks);
        Vec3 d = target.subtract(position());
        double vx = d.x / (ticks * avg);
        double vz = d.z / (ticks * avg);
        double horizontal = Math.sqrt(vx * vx + vz * vz);
        if (horizontal > 1.4) {
            vx *= 1.4 / horizontal;
            vz *= 1.4 / horizontal;
        }
        double vy = Mth.clamp((d.y / ticks + 0.5 * g * ticks) / Math.sqrt(avg), 0.35, maxUp);
        return new Vec3(vx, vy, vz);
    }

    /** ¿Pasa por encima de la red con holgura? Si nunca cruza su plano, sí. */
    private boolean clears(Vec3 velocity, NetEntity net) {
        double g = GRAVITY * BallTune.gravity((int) param(BallTune.WEIGHT));
        double drag = BallTune.drag((int) param(BallTune.AIR));
        boolean alongX = net.alongX();
        double plane = alongX ? net.getZ() : net.getX();
        double top = net.getY() + NetEntity.HEIGHT + 0.45;
        Vec3 p = position();
        Vec3 v = velocity;
        for (int i = 0; i < 120; i++) {
            v = new Vec3(v.x * drag, (v.y - g) * drag, v.z * drag);
            Vec3 next = p.add(v);
            double a = (alongX ? p.z : p.x) - plane;
            double b = (alongX ? next.z : next.x) - plane;
            if (a * b <= 0 && a != b) {
                double t = a / (a - b);
                if (p.y + (next.y - p.y) * t < top) return false;
            }
            p = next;
            if (p.y < net.getY() - 3) break;
        }
        return true;
    }

    /**
     * Golpe de un mob: lanza la pelota en parábola para que caiga en target. Con una red, prueba arcos cada vez
     * más altos hasta que pase por encima.
     */
    public void hitToward(Vec3 target, NetEntity net) {
        mode = 0;
        hitCooldown = 8;
        touches++;
        Vec3 v = launch(target, 24, net == null ? 1.3 : 2.2);
        if (net != null) {
            // Punto de caída con algo de dispersión y arco variable: a veces justo por encima de la red, a veces bien alto.
            Vec3 aim = target.add((random.nextDouble() - 0.5) * 0.9, 0, (random.nextDouble() - 0.5) * 0.9);
            int first = -1;
            for (int ticks = 20; ticks <= 72; ticks += 2) {
                v = launch(aim, ticks, 2.2);
                if (clears(v, net)) {
                    first = ticks;
                    break;
                }
            }
            if (first > 0) {
                int extra = random.nextInt(100) < 30 ? 0 : 2 * (1 + random.nextInt(6));
                for (int ticks = Math.min(72, first + extra); ticks >= first; ticks -= 2) {
                    Vec3 candidate = launch(aim, ticks, 2.2);
                    if (clears(candidate, net)) {
                        v = candidate;
                        break;
                    }
                }
            }
        }
        setDeltaMovement(v);
        hasImpulse = true;
        fx(1f, 1.1f);
    }

    public void hitToward(Vec3 target) {
        hitToward(target, null);
    }

    private void landed() {
        if (lastHitter != null && level() instanceof ServerLevel server) {
            Player player = server.getPlayerByUUID(lastHitter);
            if (player != null) {
                player.displayClientMessage(Component.translatable("message.voley.suelo", touches), true);
            }
        }
        touches = 0;
    }

    private void count(Player player) {
        touches++;
        lastHitter = player.getUUID();
        hitCooldown = 3;
        player.displayClientMessage(Component.translatable("message.voley.toques", touches), true);
    }

    private void fx(float volume, float pitch) {
        if (!(level() instanceof ServerLevel server)) return;
        server.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.2, getZ(), 4, 0.12, 0.12, 0.12, 0.1);
        server.playSound(null, getX(), getY(), getZ(), SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.PLAYERS, volume, pitch);
        server.playSound(null, getX(), getY(), getZ(), SoundEvents.WOOL_HIT, SoundSource.PLAYERS, volume, pitch * 0.8f);
    }

    /** Golpe con la mano: sale hacia donde miras. Con Shift se levanta hasta la altura de la cabeza. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved()) return true;
        if (!(source.getEntity() instanceof Player player)) return false;
        if (source.getDirectEntity() != player) return false;
        if (hitCooldown > 0) return true;
        if (player.isShiftKeyDown()) {
            lift(player);
            return true;
        }
        double base = Math.max(1, player.getAttributeValue(Attributes.ATTACK_DAMAGE));
        float strength = Mth.clamp((float) (amount / base), 0.2f, 1.2f);
        boolean spike = !player.onGround() && player.fallDistance > 0;
        Vec3 look = player.getLookAngle();
        mode = spike ? 1 : 0;
        // Una pelota más pesada sale más despacio con el mismo golpe.
        double speed = (0.5 + 0.7 * strength + (player.isSprinting() ? 0.15 : 0) + (spike ? 0.25 : 0))
                / Math.sqrt(BallTune.gravity((int) param(BallTune.WEIGHT)));
        double up = 0.2 + (1 - Math.min(1, strength)) * 0.15;
        // Minimo de altura: si miras al suelo la pelota igual se despega.
        setDeltaMovement(look.x * speed, Math.max(look.y * speed + up, 0.25), look.z * speed);
        hasImpulse = true;
        count(player);
        fx(0.8f + (spike ? 0.4f : 0), spike ? 1.9f : 1.4f);
        return true;
    }

    /** Sube la pelota por encima de la cabeza del jugador para poder rematarla. */
    private void lift(Player player) {
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1e-4 ? Vec3.ZERO : flat.normalize();
        Vec3 target = player.getEyePosition().add(flat.scale(0.5)).add(0, 0.55, 0);
        if (!level().noCollision(this, getBoundingBox().move(target.subtract(position())))) {
            target = player.position().add(0, player.getBbHeight() + 0.35, 0);
        }
        mode = 0;
        setPos(target.x, target.y, target.z);
        setDeltaMovement(player.getDeltaMovement().x * 0.5, 0.2, player.getDeltaMovement().z * 0.5);
        hasImpulse = true;
        hitCooldown = 5;
        lerpSteps = 0;
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 6, 0.12, 0.12, 0.12, 0.02);
            server.playSound(null, getX(), getY(), getZ(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.8f, 1.6f);
        }
    }

    /** Clic derecho: toque de dedos (colocación) hacia arriba. Con Shift se recoge. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        // Con el silbato en la mano: se le enseña esta pelota a un delfín.
        if (player.getItemInHand(hand).getItem() instanceof WhistleItem) {
            if (!level().isClientSide) WhistleItem.pickBall(player, player.getItemInHand(hand), this);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        // Con el inflador en la mano: hincha (o con Shift, deshincha).
        if (player.getItemInHand(hand).getItem() instanceof InflatorItem) {
            if (level().isClientSide) return InteractionResult.SUCCESS;
            int next = InflatorItem.step(player, sizeLevel());
            if (next >= 0) {
                setSizeLevel(next);
                if (level() instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.CLOUD, getX(), getY() + diameter() / 2, getZ(), 8, diameter() / 3, diameter() / 3, diameter() / 3, 0.02);
                }
            }
            return InteractionResult.CONSUME;
        }
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            ItemStack stack = getPickResult();
            if (!player.getInventory().add(stack)) spawnAtLocation(stack);
            playSound(SoundEvents.ITEM_PICKUP, 0.5f, 1.2f);
            discard();
            return InteractionResult.CONSUME;
        }
        if (hitCooldown > 0) return InteractionResult.CONSUME;
        Vec3 look = player.getLookAngle();
        mode = 0;
        setDeltaMovement(look.x * 0.22, 0.55, look.z * 0.22);
        hasImpulse = true;
        count(player);
        fx(0.5f, 1.8f);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(VARIANT, tag.getInt("Variant"));
        entityData.set(SIZE, Mth.clamp(tag.getInt("Size"), 0, SIZES.length - 1));
        entityData.set(PATTERN, tag.getInt("Pat"));
        rachaLevel = tag.getInt("Racha");
        touches = tag.getInt("Touches");
        entityData.set(STRIPE_A, tag.contains("SA") ? tag.getInt("SA") : -1);
        entityData.set(STRIPE_B, tag.contains("SB") ? tag.getInt("SB") : -1);
        entityData.set(STRIPE_C, tag.contains("SC") ? tag.getInt("SC") : -1);
        int[] saved = tag.getIntArray("Tune");
        tune = saved.length == BallTune.N ? BallTune.of(saved).toArray() : BallTune.DEFAULT.toArray();
        mode = tag.getInt("Mode");
        setMark(tag.hasUUID("Mark") ? tag.getUUID("Mark") : null);
        setHead(tag.contains("Head") ? ResolvableProfile.CODEC.parse(NbtOps.INSTANCE, tag.get("Head")).result().orElse(null) : null);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Variant", entityData.get(VARIANT));
        tag.putInt("Size", entityData.get(SIZE));
        tag.putInt("Pat", entityData.get(PATTERN));
        tag.putInt("Racha", rachaLevel);
        tag.putInt("Touches", touches);
        tag.putInt("SA", entityData.get(STRIPE_A));
        tag.putInt("SB", entityData.get(STRIPE_B));
        tag.putInt("SC", entityData.get(STRIPE_C));
        tag.putIntArray("Tune", tune);
        tag.putInt("Mode", mode);
        if (mark() != null) tag.putUUID("Mark", mark());
        if (head() != null) {
            ResolvableProfile.CODEC.encodeStart(NbtOps.INSTANCE, head()).result().ifPresent(value -> tag.put("Head", value));
        }
    }
}
