package com.cacharros;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class HookEntity extends Entity {
    private static final EntityDataAccessor<Integer> OWNER =
            SynchedEntityData.defineId(HookEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ATTACHED =
            SynchedEntityData.defineId(HookEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<BlockPos> BLOCK =
            SynchedEntityData.defineId(HookEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Vector3f> OFFSET =
            SynchedEntityData.defineId(HookEntity.class, EntityDataSerializers.VECTOR3);

    private LivingEntity caught;
    private int caughtTicks;

    public HookEntity(EntityType<? extends HookEntity> type, Level level) {
        super(type, level);
    }

    public HookEntity(Level level, Player owner) {
        this(Cacharros.HOOK, level);
        entityData.set(OWNER, owner.getId());
        setPos(owner.getX(), owner.getEyeY() - 0.1, owner.getZ());
        setDeltaMovement(owner.getLookAngle().scale(3.2));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, 0);
        builder.define(ATTACHED, false);
        builder.define(BLOCK, BlockPos.ZERO);
        builder.define(OFFSET, new Vector3f());
    }

    public int getOwnerId() {
        return entityData.get(OWNER);
    }

    public boolean isAttached() {
        return entityData.get(ATTACHED);
    }

    public Vec3 anchor() {
        Vector3f o = entityData.get(OFFSET);
        return Vec3.atLowerCornerOf(entityData.get(BLOCK)).add(o.x(), o.y(), o.z());
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (isAttached()) setPos(anchor());
            return;
        }
        if (!(level().getEntity(getOwnerId()) instanceof Player owner) || !owner.isAlive()
                || !Util.holds(owner, Cacharros.GANCHO) || distanceTo(owner) > 48) {
            discard();
            return;
        }
        if (caught != null) {
            reelIn(owner);
        } else if (isAttached()) {
            BlockPos pos = entityData.get(BLOCK);
            if (level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty()) discard();
            else owner.resetFallDistance();
        } else {
            fly(owner);
        }
    }

    private void fly(Player owner) {
        Vec3 from = position();
        Vec3 to = from.add(getDeltaMovement());
        BlockHitResult block = level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (block.getType() != HitResult.Type.MISS) to = block.getLocation();

        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level(), this, from, to,
                getBoundingBox().expandTowards(getDeltaMovement()).inflate(1),
                e -> e instanceof LivingEntity && !(e instanceof Player) && e.isAlive() && !Util.isBoss(e));

        if (hit != null) {
            caught = (LivingEntity) hit.getEntity();
            clunk(1.6f);
        } else if (block.getType() != HitResult.Type.MISS) {
            BlockPos pos = block.getBlockPos();
            Vec3 offset = to.subtract(Vec3.atLowerCornerOf(pos));
            entityData.set(BLOCK, pos);
            entityData.set(OFFSET, new Vector3f((float) offset.x, (float) offset.y, (float) offset.z));
            entityData.set(ATTACHED, true);
            setPos(to);
            setDeltaMovement(Vec3.ZERO);
            clunk(1f);
            ((ServerLevel) level()).sendParticles(
                    new BlockParticleOption(ParticleTypes.BLOCK, level().getBlockState(pos)),
                    to.x, to.y, to.z, 14, 0.1, 0.1, 0.1, 0.05);
        } else {
            setPos(to);
            if (tickCount > 13) discard();
        }
    }

    // Enganchar a un bicho lo arrastra hacia ti.
    private void reelIn(Player owner) {
        if (!caught.isAlive() || caught.distanceTo(owner) < 3 || ++caughtTicks > 25) {
            discard();
            return;
        }
        Vec3 pull = owner.position().subtract(caught.position()).normalize().scale(1.1).add(0, 0.15, 0);
        caught.setDeltaMovement(pull);
        caught.hurtMarked = true;
        caught.resetFallDistance();
        setPos(caught.getX(), caught.getY() + caught.getBbHeight() * 0.5, caught.getZ());
    }

    private void clunk(float pitch) {
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.5f, pitch);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 4096;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
