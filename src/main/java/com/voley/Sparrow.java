package com.voley;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Gorrión. Anda a saltitos, picotea y hace vuelos cortos; se acerca a quien lleve semillas, se domestica con una,
 * sigue a su dueño, duerme hecho una bolita cuando se le pide que se quede y se sube a su cabeza o a sus hombros.
 * Nace macho o hembra a partes iguales, cada uno con su plumaje.
 */
public class Sparrow extends FlyingBird {
    private static final EntityDataAccessor<Boolean> RESTING = SynchedEntityData.defineId(Sparrow.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FEMALE = SynchedEntityData.defineId(Sparrow.class, EntityDataSerializers.BOOLEAN);
    /** Aviso al cliente de que acaba de piar, para que abra el pico. */
    private static final byte CHIRP = 100;
    private static final int CHIRP_TICKS = 8;
    private static final Flight FLIGHT = new Flight(0.16, 10f, 20f, 0.7, 40, 60, 0.12, 0.08, 5f, 25f);
    /** Sitios en los que se acomoda, por orden: la cabeza y después los hombros. */
    private static final int[] SLOTS = {2, 0, 1};

    private int chirp;

    // Recado del silbato de tubo: pulsar un botón y volver donde estaba.
    private BlockPos button;
    private boolean returning;
    private int errandTime;
    private UUID host;
    private Vec3 home;
    /** Botones pulsados (para las pruebas). */
    public int pressed;

    public Sparrow(EntityType<? extends Sparrow> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return net.minecraft.world.entity.Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(RESTING, false);
        builder.define(FEMALE, false);
    }

    public boolean isFemale() {
        return entityData.get(FEMALE);
    }

    public void setFemale(boolean female) {
        entityData.set(FEMALE, female);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
            SpawnGroupData data) {
        setFemale(random.nextBoolean());
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override
    protected Item laidEgg() {
        return Voley.SPARROW_LAID_EGG;
    }

    /** Dormido: quieto en el suelo porque se lo han pedido. */
    public boolean isResting() {
        return entityData.get(RESTING);
    }

    /** Dormido o parpadeando, cada uno a su ritmo. */
    public boolean eyesClosed() {
        return isResting() || (tickCount + getId() * 37) % 70 < 3;
    }

    /** Cuánto tiene abierto el pico (0 a 1). */
    public float chirpOpen(float partial) {
        return chirp <= 0 ? 0f : Math.abs(Mth.sin((chirp - partial) / CHIRP_TICKS * Mth.PI * 2));
    }

    @Override
    protected Flight flight() {
        return FLIGHT;
    }

    @Override
    protected int nextRest() {
        return 300 + random.nextInt(500);
    }

    /** Un revoloteo corto hasta otro sitio cercano. */
    @Override
    public void takeOff() {
        Vec3 spot = spotNear(position());
        Vec3 middle = position().add(spot).scale(0.5).add(0, 1.0, 0);
        takeOff(roomy(position(), middle) ? List.of(middle) : List.of(), spot);
    }

    @Override
    protected float flapAmplitude(double dy) {
        return 1f;
    }

    @Override
    protected float flapSpeed(double dy) {
        return 1.7f;
    }

    @Override
    protected void registerGoals() {
        addGroundGoals(1.0);
    }

    /** A quién va detrás ahora: su dueño o, si no tiene, quien le enseñe semillas. */
    private Player companion() {
        if (owner != null) {
            Player player = level().getPlayerByUUID(owner);
            if (player == null || player.isSpectator()) return null;
            double far = distanceToSqr(player);
            return far > 2.2 * 2.2 && far <= 10 * 10 ? player : null;
        }
        Player player = level().getNearestPlayer(getX(), getY(), getZ(), 8,
                EntitySelector.NO_SPECTATORS.and(p -> ((Player) p).isHolding(s -> s.is(ItemTags.CHICKEN_FOOD))));
        return player != null && distanceToSqr(player) > 1.6 * 1.6 ? player : null;
    }

    @Override
    protected boolean busy() {
        return sitting || perched() || companion() != null;
    }

    /** Echado en su sitio (no encima de nadie). */
    public boolean satDown() {
        return sitting && !perched();
    }

    public boolean onErrand() {
        return button != null;
    }

    @Override
    protected boolean guided() {
        return onErrand();
    }

    /** Ir volando a pulsar un botón. Al terminar vuelve a donde estaba: encima del jugador o a su sitio. */
    public void errand(BlockPos pos) {
        leaveHouse();
        if (button == null) {
            host = perched() && level().getEntity(perchedOn()) instanceof Player player ? player.getUUID() : null;
            home = sitting ? position() : null;
        }
        if (perched()) getDown();
        sitting = false;
        entityData.set(RESTING, false);
        button = pos.immutable();
        returning = false;
        errandTime = 0;
        getNavigation().stop();
        playAmbientSound();
    }

    private void endErrand() {
        button = null;
        if (airborne()) setDown();
    }

    /** Un punto pegado a la cara visible del botón. */
    private Vec3 buttonPoint(BlockState state) {
        VoxelShape shape = state.getShape(level(), button);
        Vec3 center = shape.isEmpty() ? new Vec3(0.5, 0.5, 0.5) : shape.bounds().getCenter();
        AttachFace face = state.getValue(FaceAttachedHorizontalDirectionalBlock.FACE);
        Direction out = face == AttachFace.FLOOR ? Direction.UP : face == AttachFace.CEILING ? Direction.DOWN
                : state.getValue(FaceAttachedHorizontalDirectionalBlock.FACING);
        return center.add(Vec3.atLowerCornerOf(button)).add(Vec3.atLowerCornerOf(out.getNormal()).scale(0.3));
    }

    /** Vuela derecho al punto. Devuelve la distancia que queda. */
    private double dash(Vec3 point) {
        if (!airborne()) takeOff(List.of(), null);
        setState(FLYING);
        airTime++;
        fallDistance = 0;
        Vec3 d = point.subtract(position().add(0, getBbHeight() / 2, 0));
        double far = d.length();
        if (far < 1.0e-4) return 0;
        Vec3 want = d.scale(Math.min(0.24, 0.05 + far * 0.12) / far);
        // Contra una pared, sube para saltarla.
        if (horizontalCollision && Math.hypot(d.x, d.z) > 0.5) want = new Vec3(want.x, 0.18, want.z);
        setDeltaMovement(getDeltaMovement().lerp(want, 0.5));
        if (Math.hypot(d.x, d.z) > 0.2) {
            float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90f;
            setYRot(yaw);
            yBodyRot = yaw;
            yHeadRot = yaw;
        }
        flapNoise(false, want.y);
        return far;
    }

    private void runErrand() {
        errandTime++;
        if (!returning) {
            BlockState state = level().getBlockState(button);
            if (!TubeWhistleItem.presses(state) || errandTime > 300) {
                errandTime = 0;
                returning = true;
                return;
            }
            if (dash(buttonPoint(state)) < 0.45) {
                if (state.getBlock() instanceof net.minecraft.world.level.block.LeverBlock lever) {
                    lever.pull(state, level(), button, null);
                } else if (state.getBlock() instanceof ButtonBlock block && !state.getValue(ButtonBlock.POWERED)) {
                    block.press(state, level(), button, null);
                }
                pressed++;
                playAmbientSound();
                errandTime = 0;
                returning = true;
            }
            return;
        }
        if (host != null) {
            Player player = level().getPlayerByUUID(host);
            if (player == null || !canCarry(player)) {
                endErrand();
                return;
            }
            Vec3 spot = player.position().add(0, player.getBbHeight() + 0.3, 0);
            if (dash(spot) < 0.9 || errandTime > 200) {
                button = null;
                tryPerch(player);
                if (!perched()) setDown();
            }
        } else if (home != null) {
            if (dash(home.add(0, getBbHeight() / 2 + 0.05, 0)) < 0.3 || errandTime > 200) {
                setPos(home.x, home.y, home.z);
                sitting = true;
                endErrand();
            }
        } else {
            endErrand();
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        entityData.set(RESTING, sitting && !airborne() && !perched() && onGround());
        if (onErrand()) {
            runErrand();
            return;
        }
        if (perched()) return;
        if (homeStep()) return;
        if (airborne()) {
            fly();
            return;
        }
        if (isInWater()) {
            takeOff();
            return;
        }
        if (sitting) {
            getNavigation().stop();
            return;
        }
        if (follow()) return;
        Player friend = companion();
        if (friend != null) {
            getLookControl().setLookAt(friend, 30f, 30f);
            if (tickCount % 10 == 0 || getNavigation().isDone()) getNavigation().moveTo(friend, 1.35);
        } else if (owner == null && --rest <= 0) {
            takeOff();
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // Si se cae, frena batiendo las alitas.
        Vec3 v = getDeltaMovement();
        if (!airborne() && !perched() && !onGround() && !isInWater() && v.y < 0) setDeltaMovement(v.x, v.y * 0.6, v.z);
    }

    @Override
    public void tick() {
        super.tick();
        if (chirp > 0) chirp--;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(ItemTags.CHICKEN_FOOD) && (!isTamed() || getHealth() < getMaxHealth())) {
            if (!level().isClientSide) {
                stack.consume(1, player);
                if (!isTamed()) {
                    tame(player.getUUID());
                    player.displayClientMessage(Component.translatable("entity.voley.sparrow.tamed"), true);
                } else {
                    heal(3);
                }
                playSound(SoundEvents.PARROT_EAT, 0.5f, 1.8f);
                playAmbientSound();
                hearts(5);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        // Sin dueño, una caricia: pía y le salen corazones.
        if (!isTamed() && hand == InteractionHand.MAIN_HAND && stack.isEmpty()) {
            if (!level().isClientSide) {
                playAmbientSound();
                hearts(2);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    private void hearts(int count) {
        ((ServerLevel) level()).sendParticles(ParticleTypes.HEART, getX(), getY() + 0.6, getZ(), count, 0.2, 0.15, 0.2, 0.02);
    }

    @Override
    protected void tryPerch(Player player) {
        List<FlyingBird> others = riding(player);
        for (int slot : SLOTS) {
            if (others.stream().anyMatch(b -> b.perchSlot() == slot)) continue;
            perchOn(player, slot);
            entityData.set(RESTING, false);
            playSound(Voley.CROW_FLAP, 0.3f, 1.6f);
            return;
        }
    }

    @Override
    protected float perchYaw(Player host, float partial) {
        return perchSlot() == 2 ? Mth.rotLerp(partial, host.yHeadRotO, host.yHeadRot) : super.perchYaw(host, partial);
    }

    @Override
    public Vec3 perchPoint(Player host, float partial) {
        boolean low = host.isCrouching();
        double size = host.getScale();
        Vec3 at = host.getPosition(partial);
        if (perchSlot() == 2) return at.add(0, (low ? 1.55 : 1.87) * size, 0);
        double side = (perchSlot() == 0 ? -0.4 : 0.4) * size;
        return at.add(right(perchYaw(host, partial)).scale(side)).add(0, (low ? 1.18 : 1.41) * size, 0);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == CHIRP) chirp = CHIRP_TICKS;
        else super.handleEntityEvent(id);
    }

    @Override
    public void playAmbientSound() {
        super.playAmbientSound();
        if (!level().isClientSide && !isResting()) level().broadcastEntityEvent(this, CHIRP);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isResting() ? null : Voley.SPARROW_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Voley.SPARROW_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Voley.SPARROW_DEATH;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 140;
    }

    @Override
    protected float getSoundVolume() {
        return 0.5f;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Female", isFemale());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setFemale(tag.getBoolean("Female"));
        entityData.set(RESTING, false);
    }
}
