package com.cacharros;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Salto y golpe sísmico: cuanto más alto caes, más grande es la onda. */
final class Slams {
    private static final class Slam {
        InteractionHand hand;
        double peak;
        int ticks;
        boolean diving;
        boolean airborne;
    }

    private static final Map<UUID, Slam> ACTIVE = new HashMap<>();

    static boolean isActive(UUID id) {
        return ACTIVE.containsKey(id) || GRACE.containsKey(id);
    }

    // Margen tras el aterrizaje, por si el daño de caída llega con retraso.
    private static final Map<UUID, Integer> GRACE = new HashMap<>();

    static void clear() {
        GRACE.clear();
        ACTIVE.clear();
    }

    static void use(ServerPlayer player, InteractionHand hand) {
        Slam slam = ACTIVE.get(player.getUUID());
        Vec3 look = player.getLookAngle();
        if (slam == null) {
            slam = new Slam();
            slam.hand = hand;
            slam.peak = player.getY();
            ACTIVE.put(player.getUUID(), slam);
            if (player.onGround()) {
                launch(player, new Vec3(look.x * 0.7, 1.15, look.z * 0.7));
                sound(player, SoundEvents.PISTON_EXTEND, 0.7f);
                return;
            }
        }
        if (!slam.diving && !player.onGround()) {
            slam.diving = true;
            launch(player, new Vec3(look.x * 0.9, -2.0, look.z * 0.9));
            sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.5f);
        }
    }

    static void tick(MinecraftServer server) {
        GRACE.entrySet().removeIf(entry -> {
            entry.setValue(entry.getValue() - 1);
            return entry.getValue() <= 0;
        });
        ACTIVE.entrySet().removeIf(entry -> {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            Slam slam = entry.getValue();
            if (player == null || !player.isAlive() || player.isInWater() || player.isFallFlying()
                    || player.getAbilities().flying || ++slam.ticks > 300) {
                return true;
            }
            slam.peak = Math.max(slam.peak, player.getY());
            if (slam.diving) {
                player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1,
                        player.getZ(), 4, 0.2, 0.4, 0.2, 0.02);
                player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY(),
                        player.getZ(), 3, 0.3, 0.3, 0.3, 0.1);
            }
            if (!player.onGround()) {
                slam.airborne = true;
                return false;
            }
            // Con lag el jugador tarda en despegar: no cuenta como aterrizaje hasta haber volado.
            if (!slam.airborne) return slam.ticks > 40;
            GRACE.put(entry.getKey(), 10);
            if (player.getItemInHand(slam.hand).is(Cacharros.MARTILLO)) impact(player, slam);
            return true;
        });
    }

    private static void impact(ServerPlayer player, Slam slam) {
        ServerLevel level = player.serverLevel();
        double height = Math.max(0, slam.peak - player.getY());
        double radius = Math.min(8, 3 + height * 0.25);
        float damage = (float) Math.min(24, 4 + height * 0.6);

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(radius, 2, radius), t -> canHit(player, t))) {
            Vec3 away = target.position().subtract(player.position()).multiply(1, 0, 1);
            double distance = away.length();
            if (distance > radius) continue;
            float falloff = (float) (1 - 0.5 * distance / radius);
            target.hurt(level.damageSources().playerAttack(player), damage * falloff);
            Vec3 push = away.normalize().scale(1.1 * falloff);
            target.setDeltaMovement(push.x, 0.4 + 0.5 * falloff, push.z);
            target.hurtMarked = true;
        }

        // Anillos de escombros del bloque que se pisa. No rompe nada.
        BlockState ground = level.getBlockState(BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ()));
        if (!ground.isAir()) {
            BlockParticleOption debris = new BlockParticleOption(ParticleTypes.BLOCK, ground);
            for (double r = 1.5; r <= radius; r += 1.5) {
                for (int i = 0; i < r * 8; i++) {
                    double a = i / (r * 8) * Math.PI * 2;
                    level.sendParticles(debris, player.getX() + Math.cos(a) * r, player.getY() + 0.1,
                            player.getZ() + Math.sin(a) * r, 4, 0.1, 0.1, 0.1, 0.1);
                }
            }
        }
        level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 0.3, player.getZ(),
                3, 0.6, 0.1, 0.6, 0);
        level.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, player.getX(), player.getY() + 0.5, player.getZ(),
                1, 0, 0, 0, 0);
        sound(player, SoundEvents.MACE_SMASH_GROUND_HEAVY, 0.8f);
        sound(player, SoundEvents.ANVIL_LAND, 0.5f);

        ItemStack stack = player.getItemInHand(slam.hand);
        stack.hurtAndBreak(2, player, LivingEntity.getSlotForHand(slam.hand));
        player.getCooldowns().addCooldown(Cacharros.MARTILLO, 50);
    }

    private static boolean canHit(ServerPlayer player, LivingEntity target) {
        if (target == player || !target.isAlive() || target instanceof ArmorStand) return false;
        if (target instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID())) return false;
        return !(target instanceof Player other) || player.canHarmPlayer(other);
    }

    private static void launch(ServerPlayer player, Vec3 velocity) {
        player.setDeltaMovement(velocity);
        player.hurtMarked = true;
    }

    private static void sound(ServerPlayer player, net.minecraft.sounds.SoundEvent sound, float pitch) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                sound, SoundSource.PLAYERS, 1.2f, pitch);
    }
}
