package com.cacharros;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Agarra bichos, bloques y TNT, y lánzalos. */
final class Telekinesis {
    private static final class Held {
        Entity entity;
        int ticks;
    }

    private static final class Thrown {
        Entity entity;
        UUID owner;
        double speed;
        int ticks;
    }

    private static final Map<UUID, Held> HELD = new HashMap<>();
    private static final List<Thrown> THROWN = new ArrayList<>();

    static void clear() {
        HELD.clear();
        THROWN.clear();
    }

    static boolean isHolding(UUID player) {
        return HELD.containsKey(player);
    }

    static void use(ServerPlayer player, InteractionHand hand) {
        Held held = HELD.remove(player.getUUID());
        if (held == null || held.entity.isRemoved() || held.entity.level() != player.level()) {
            Entity target = grab(player);
            if (target == null) return;
            target.stopRiding();
            // Sin este tirón, un bloque recién arrancado cae y se vuelve a colocar solo.
            if (target instanceof FallingBlockEntity) move(target, new Vec3(0, 0.45, 0));
            Held next = new Held();
            next.entity = target;
            HELD.put(player.getUUID(), next);
            player.getItemInHand(hand).hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            sound(player, SoundEvents.BEACON_ACTIVATE, 1.8f);
        } else if (player.isShiftKeyDown()) {
            move(held.entity, Vec3.ZERO);
            sound(player, SoundEvents.BEACON_DEACTIVATE, 1.8f);
        } else {
            double power = held.entity instanceof PrimedTnt ? 1.8 : 2.5;
            move(held.entity, player.getLookAngle().scale(power));
            Thrown thrown = new Thrown();
            thrown.entity = held.entity;
            thrown.owner = player.getUUID();
            thrown.speed = power;
            THROWN.add(thrown);
            sound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.6f);
        }
    }

    private static Entity grab(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(20));
        BlockHitResult block = level.clip(new ClipContext(eye, end,
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();

        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end,
                player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1),
                e -> e.isAlive() && (e instanceof FallingBlockEntity || e instanceof PrimedTnt
                        || e instanceof LivingEntity && !(e instanceof Player)
                        && !(e instanceof ArmorStand) && !Util.isBoss(e)),
                eye.distanceToSqr(end));
        if (hit != null) return hit.getEntity();

        if (block.getType() == HitResult.Type.MISS) return null;
        BlockPos pos = block.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!player.mayBuild() || !level.mayInteract(player, pos) || state.hasBlockEntity()
                || state.getDestroySpeed(level, pos) < 0 || !state.isCollisionShapeFullBlock(level, pos)) {
            return null;
        }
        if (state.is(Blocks.TNT)) {
            level.removeBlock(pos, false);
            PrimedTnt tnt = new PrimedTnt(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player);
            tnt.setFuse(80);
            level.addFreshEntity(tnt);
            return tnt;
        }
        return FallingBlockEntity.fall(level, pos, state);
    }

    static void tick(MinecraftServer server) {
        HELD.entrySet().removeIf(entry -> {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            Held held = entry.getValue();
            Entity entity = held.entity;
            if (player == null || !player.isAlive() || entity.isRemoved() || entity.level() != player.level()
                    || !Util.holds(player, Cacharros.GUANTE) || entity.distanceTo(player) > 30
                    || ++held.ticks > 200) {
                return true;
            }
            Vec3 point = player.getEyePosition().add(player.getLookAngle().scale(3 + entity.getBbWidth()));
            double y = Math.max(point.y, player.getY() + 0.8);
            Vec3 pull = new Vec3(point.x, y - entity.getBbHeight() / 2, point.z)
                    .subtract(entity.position()).scale(0.5);
            if (pull.length() > 2) pull = pull.normalize().scale(2);
            if (entity instanceof Bombucho bomb) bomb.disarm();
            move(entity, pull);
            player.serverLevel().sendParticles(ParticleTypes.PORTAL, entity.getX(),
                    entity.getY() + entity.getBbHeight() / 2, entity.getZ(), 3, 0.2, 0.2, 0.2, 0.1);
            Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.8)).add(0, -0.3, 0);
            Vec3 beam = entity.position().add(0, entity.getBbHeight() / 2, 0).subtract(hand);
            for (int i = 1; i < 6; i++) {
                Vec3 p = hand.add(beam.scale((i + (held.ticks % 4) / 4.0) / 6));
                player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
            return false;
        });

        THROWN.removeIf(thrown -> {
            Entity entity = thrown.entity;
            ServerPlayer owner = server.getPlayerList().getPlayer(thrown.owner);
            if (owner == null || ++thrown.ticks > 60) return true;
            if (!(entity.level() instanceof ServerLevel level)) return true;

            List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class,
                    entity.getBoundingBox().inflate(0.6),
                    v -> v != entity && v != owner && v.isAlive()
                            && !(v instanceof Player other && !owner.canHarmPlayer(other)));
            level.sendParticles(ParticleTypes.CRIT, entity.getX(), entity.getY() + entity.getBbHeight() / 2,
                    entity.getZ(), 2, 0.1, 0.1, 0.1, 0);
            boolean crashed = thrown.ticks > 1 && (entity.isRemoved() || entity.onGround()
                    || entity.horizontalCollision || entity.verticalCollision);
            if (entity instanceof Bombucho bomb) {
                // Un Bombucho lanzado explota al chocar.
                bomb.disarm();
                if (victims.isEmpty() && !crashed) return false;
                bomb.explode();
                return true;
            }
            if (victims.isEmpty() && !crashed) {
                thrown.speed = entity.getDeltaMovement().length();
                return false;
            }
            // Daño proporcional a la velocidad, para el lanzado y para lo que golpee.
            float damage = (float) (thrown.speed * 5);
            if (damage < 3) return true;
            victims.forEach(v -> v.hurt(level.damageSources().playerAttack(owner), damage));
            if (entity instanceof LivingEntity living) {
                living.hurt(level.damageSources().playerAttack(owner), damage * 0.6f);
            }
            level.sendParticles(ParticleTypes.CRIT, entity.getX(), entity.getY() + 0.5, entity.getZ(),
                    25, 0.4, 0.4, 0.4, 0.5);
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.6f, 1.4f);
            return true;
        });
    }

    private static void move(Entity entity, Vec3 velocity) {
        entity.setDeltaMovement(velocity);
        entity.hurtMarked = true;
        entity.hasImpulse = true;
        entity.resetFallDistance();
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                sound, SoundSource.PLAYERS, 0.8f, pitch);
    }
}
