package com.voley;

import java.util.UUID;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Pelota de vóley: física propia (rebota, rueda, choca con la red) y se juega a golpes. */
public class BallEntity extends Entity {
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(BallEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STRIPE_A = SynchedEntityData.defineId(BallEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STRIPE_B = SynchedEntityData.defineId(BallEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STRIPE_C = SynchedEntityData.defineId(BallEntity.class, EntityDataSerializers.INT);
    private static final double GRAVITY = 0.045;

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

    public DyeColor variant() {
        return DyeColor.byId(entityData.get(VARIANT));
    }

    public void setVariant(DyeColor color) {
        entityData.set(VARIANT, color.getId());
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

    public int mode() {
        return mode;
    }

    public BallTune tune() {
        return BallTune.of(tune);
    }

    public void setTune(BallTune value) {
        tune = value.toArray();
    }

    /** Copia diseño, franjas y ajustes desde el objeto. */
    public void apply(ItemStack stack) {
        if (!(stack.getItem() instanceof BallItem item)) return;
        setVariant(item.color());
        if (item.isCustom()) setStripes(stack.getOrDefault(Voley.STRIPES, BallStripes.DEFAULT));
        setTune(stack.getOrDefault(Voley.TUNE, BallTune.DEFAULT));
    }

    /** El objeto que se recoge: conserva franjas y ajustes. */
    public ItemStack toStack() {
        ItemStack stack = new ItemStack(isCustom() ? Voley.BALL_CUSTOM : Voley.BALLS.get(variant()));
        if (isCustom()) stack.set(Voley.STRIPES, new BallStripes(stripe(0), stripe(1), stripe(2)));
        BallTune value = tune();
        if (!value.isDefault()) stack.set(Voley.TUNE, value);
        return stack;
    }

    private double param(int param) {
        return tune[BallTune.index(mode, param)];
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(VARIANT, 0);
        builder.define(STRIPE_A, -1);
        builder.define(STRIPE_B, -1);
        builder.define(STRIPE_C, -1);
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

    @Override
    public void tick() {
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
            return;
        }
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
            double drag = BallTune.drag((int) param(BallTune.AIR));
            v = v.multiply(drag, drag, drag);
        }
        if (onGround() && v.horizontalDistanceSqr() < 1e-4) v = new Vec3(0, v.y, 0);
        Vec3 pre = v;
        setDeltaMovement(v);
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
                ny = -pre.y * Mth.clamp(0.72 * Math.pow(weight, -0.25), 0.45, 0.9);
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
        entityData.set(STRIPE_A, tag.contains("SA") ? tag.getInt("SA") : -1);
        entityData.set(STRIPE_B, tag.contains("SB") ? tag.getInt("SB") : -1);
        entityData.set(STRIPE_C, tag.contains("SC") ? tag.getInt("SC") : -1);
        int[] saved = tag.getIntArray("Tune");
        tune = saved.length == BallTune.N ? BallTune.of(saved).toArray() : BallTune.DEFAULT.toArray();
        mode = tag.getInt("Mode");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Variant", entityData.get(VARIANT));
        tag.putInt("SA", entityData.get(STRIPE_A));
        tag.putInt("SB", entityData.get(STRIPE_B));
        tag.putInt("SC", entityData.get(STRIPE_C));
        tag.putIntArray("Tune", tune);
        tag.putInt("Mode", mode);
    }
}
