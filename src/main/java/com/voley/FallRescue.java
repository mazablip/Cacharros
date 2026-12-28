package com.voley;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Vigila las caídas: recuerda el último bloque pisado y, si la caída es grande, avisa a un buitre manso del jugador. */
public final class FallRescue {
    /** Cuánto hay que haber bajado ya para que el buitre reaccione. */
    private static final double TRIGGER_DROP = 3.5;
    /** Caída total (desde el bloque pisado hasta el suelo) que se considera peligrosa. */
    private static final double DANGER_DROP = 8;

    private static final class Track {
        Vec3 safe;
        Vec3 last;
        ResourceKey<Level> dimension;
        /** Ya se ha rescatado en esta caída. */
        boolean used;
    }

    private static final Map<UUID, Track> TRACKS = new HashMap<>();

    public static void clear() {
        TRACKS.clear();
    }

    static void tick(ServerPlayer player) {
        Track track = TRACKS.computeIfAbsent(player.getUUID(), k -> new Track());
        Vec3 now = player.position();
        boolean jumped = track.last != null && track.last.distanceToSqr(now) > 8 * 8;
        boolean falling = track.last != null && now.y < track.last.y;
        track.last = now;
        // Un teletransporte o un cambio de dimensión no son una caída.
        if (jumped || track.dimension != player.level().dimension()) {
            track.safe = null;
            track.dimension = player.level().dimension();
            return;
        }
        if (player.isPassenger()) return;
        if (player.onGround()) {
            Vec3 spot = standingSpot(player);
            if (spot != null) {
                track.safe = spot;
                track.used = false;
            }
            return;
        }
        Vec3 safe = track.safe;
        if (safe == null || track.used || !falling || safe.y - now.y < TRIGGER_DROP || !canRescue(player)) return;
        if (Math.hypot(now.x - safe.x, now.z - safe.z) > 24 || safe.y - landingHeight(player) < DANGER_DROP) return;
        player.serverLevel().getEntitiesOfClass(Vulture.class, player.getBoundingBox().inflate(64, 160, 64),
                        v -> v.isAlive() && player.getUUID().equals(v.owner()) && !v.isVehicle() && !v.isNoAi() && !v.isBaby())
                // El del brazo primero; si no, el más cercano. Uno mandado a quedarse solo si no hay otro.
                .stream().min(Comparator.<Vulture>comparingInt(v -> v.perchedOn() == player.getId() ? 0 : v.isSitting() ? 2 : 1)
                        .thenComparingDouble(v -> v.distanceToSqr(player)))
                .ifPresent(vulture -> {
                    vulture.startRescue(player, safe);
                    track.used = true;
                });
    }

    private static boolean canRescue(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.getAbilities().flying
                && !player.isFallFlying() && !player.isInWater() && !player.isInLava() && !player.onClimbable()
                && !player.isSleeping() && !player.hasEffect(MobEffects.SLOW_FALLING) && !player.hasEffect(MobEffects.LEVITATION);
    }

    /** Altura de lo primero que hay debajo; si es agua no hay peligro, y si no hay nada es el vacío. */
    private static double landingHeight(ServerPlayer player) {
        Vec3 from = player.position();
        BlockHitResult hit = player.level().clip(new ClipContext(from, new Vec3(from.x, player.level().getMinBuildHeight() - 1, from.z),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
        if (hit.getType() == HitResult.Type.MISS) return -Double.MAX_VALUE;
        if (player.level().getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) return Double.MAX_VALUE;
        return hit.getLocation().y;
    }

    /** Centro de la cara de arriba del bloque que lo sostiene (en el borde, el que de verdad pisa). */
    private static Vec3 standingSpot(ServerPlayer player) {
        AABB box = player.getBoundingBox();
        Vec3 best = null;
        for (double x : new double[] {player.getX(), box.minX + 0.01, box.maxX - 0.01}) {
            for (double z : new double[] {player.getZ(), box.minZ + 0.01, box.maxZ - 0.01}) {
                BlockPos pos = BlockPos.containing(x, box.minY - 0.05, z);
                VoxelShape shape = player.level().getBlockState(pos).getCollisionShape(player.level(), pos);
                if (shape.isEmpty()) continue;
                double top = pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
                if (top > box.minY + 0.1) continue;
                Vec3 spot = new Vec3(pos.getX() + 0.5, top, pos.getZ() + 0.5);
                if (best == null || spot.distanceToSqr(player.position()) < best.distanceToSqr(player.position())) best = spot;
            }
        }
        return best;
    }

    private FallRescue() {
    }
}
