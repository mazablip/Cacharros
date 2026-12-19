package com.voley;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/** Red tendida entre dos postes. Tiene colisión como una valla y solo cae si se rompe uno de los postes. */
public class NetEntity extends Entity {
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(NetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> HALF = SynchedEntityData.defineId(NetEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> ALONG_X = SynchedEntityData.defineId(NetEntity.class, EntityDataSerializers.BOOLEAN);
    public static final float HEIGHT = 1.0f;

    private BlockPos postA = BlockPos.ZERO;
    private BlockPos postB = BlockPos.ZERO;

    public NetEntity(EntityType<? extends NetEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public void setup(BlockPos a, BlockPos b, DyeColor color) {
        postA = a;
        postB = b;
        boolean alongX = a.getZ() == b.getZ();
        entityData.set(COLOR, color.getId());
        entityData.set(ALONG_X, alongX);
        entityData.set(HALF, (alongX ? Math.abs(a.getX() - b.getX()) : Math.abs(a.getZ() - b.getZ())) / 2f);
        setPos((a.getX() + b.getX()) / 2.0 + 0.5, a.getY(), (a.getZ() + b.getZ()) / 2.0 + 0.5);
    }

    public DyeColor color() {
        return DyeColor.byId(entityData.get(COLOR));
    }

    public BlockPos postA() {
        return postA;
    }

    public BlockPos postB() {
        return postB;
    }

    public float half() {
        return entityData.get(HALF);
    }

    public boolean alongX() {
        return entityData.get(ALONG_X);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(COLOR, 0);
        builder.define(HALF, 1f);
        builder.define(ALONG_X, true);
    }

    @Override
    protected AABB makeBoundingBox() {
        double half = half() + 0.12;
        return alongX()
                ? new AABB(getX() - half, getY(), getZ() - 0.07, getX() + half, getY() + HEIGHT, getZ() + 0.07)
                : new AABB(getX() - 0.07, getY(), getZ() - half, getX() + 0.07, getY() + HEIGHT, getZ() + half);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == HALF || key == ALONG_X) setBoundingBox(makeBoundingBox());
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(Voley.NETS.get(color()));
    }

    /** La red solo se rompe si falta uno de sus dos postes (vallas o muros). */
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || tickCount % 4 != 0) return;
        if (!NetItem.isPost(level().getBlockState(postA)) || !NetItem.isPost(level().getBlockState(postB))) {
            dropAndRemove(true);
        }
    }

    /** Un jugador acaba de picar un poste: rompe al instante las redes que cuelgan de él. */
    public static void postBroken(ServerLevel level, BlockPos pos, Player player) {
        for (NetEntity net : level.getEntitiesOfClass(NetEntity.class, new AABB(pos).inflate(Voley.MAX_LENGTH + 2, 4, Voley.MAX_LENGTH + 2))) {
            if (net.postA.equals(pos) || net.postB.equals(pos)) net.dropAndRemove(!player.getAbilities().instabuild);
        }
    }

    private void dropAndRemove(boolean drop) {
        if (drop) spawnAtLocation(new ItemStack(Voley.NETS.get(color())));
        if (level() instanceof ServerLevel server) {
            server.playSound(null, getX(), getY(), getZ(), SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 1.2f, 0.9f);
            server.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.BLOCKS, 0.8f, 1.4f);
            NetEffects.burst(server, postA, postB, Voley.rgb(color()), 0.5, 2);
        }
        discard();
    }

    /** Los golpes no la rompen: se ignoran del todo. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        return true;
    }

    /** Con un tinte en la mano, cambia el color de la red. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() instanceof DyeItem dye && dye.getDyeColor() != color()) {
            if (!level().isClientSide) {
                entityData.set(COLOR, dye.getDyeColor().getId());
                if (!player.getAbilities().instabuild) stack.shrink(1);
                playSound(SoundEvents.DYE_USE, 1f, 1f);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        postA = new BlockPos(tag.getInt("Ax"), tag.getInt("Ay"), tag.getInt("Az"));
        postB = new BlockPos(tag.getInt("Bx"), tag.getInt("By"), tag.getInt("Bz"));
        setup(postA, postB, DyeColor.byId(tag.getInt("Color")));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Color", color().getId());
        tag.putInt("Ax", postA.getX());
        tag.putInt("Ay", postA.getY());
        tag.putInt("Az", postA.getZ());
        tag.putInt("Bx", postB.getX());
        tag.putInt("By", postB.getY());
        tag.putInt("Bz", postB.getZ());
    }
}
