package com.voley;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.horse.Horse;

/** Un caballo rodeado por completo de runas de tiza se convierte en pegaso. */
public final class RuneCircle {
    /** Hueco del cerco, en bloques: de 2x2 a 5x5 (vale cualquier forma cerrada). */
    private static final int MIN_INSIDE = 4;
    private static final int MAX_INSIDE = 25;

    /** Una vez por segundo se mira alrededor de cada caballo cargado. */
    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        for (ServerLevel level : server.getAllLevels()) {
            List<? extends Horse> horses = level.getEntities(EntityType.HORSE, Entity::isAlive);
            for (Horse horse : horses) {
                Set<BlockPos> runes = around(level, horse.blockPosition());
                if (runes != null) transform(level, horse, runes);
            }
        }
    }

    /** Las runas que cierran el cerco alrededor de {@code start}, o null si no está rodeado. */
    private static Set<BlockPos> around(ServerLevel level, BlockPos start) {
        if (!level.isLoaded(start) || level.getBlockState(start).is(Voley.CHALK_RUNE)) return null;
        Set<BlockPos> inside = new HashSet<>();
        Deque<BlockPos> pending = new ArrayDeque<>();
        inside.add(start);
        pending.add(start);
        while (!pending.isEmpty()) {
            BlockPos pos = pending.poll();
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos next = pos.relative(direction);
                if (!level.isLoaded(next)) return null;
                if (level.getBlockState(next).is(Voley.CHALK_RUNE) || !inside.add(next)) continue;
                // Se escapa: no hay cerco (o es demasiado grande).
                if (inside.size() > MAX_INSIDE) return null;
                pending.add(next);
            }
        }
        if (inside.size() < MIN_INSIDE) return null;
        // Incluye las de las esquinas, que solo tocan el hueco en diagonal.
        Set<BlockPos> runes = new HashSet<>();
        for (BlockPos pos : inside) {
            for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
                if (level.getBlockState(near).is(Voley.CHALK_RUNE)) runes.add(near.immutable());
            }
        }
        return runes;
    }

    /** Cambia el caballo por un pegaso con sus mismos colores, doma, dueño, montura, armadura, nombre y jinete. Gasta las runas. */
    private static void transform(ServerLevel level, Horse horse, Set<BlockPos> runes) {
        Pegasus pegasus = Voley.PEGASUS.create(level);
        if (pegasus == null) return;
        pegasus.moveTo(horse.getX(), horse.getY(), horse.getZ(), horse.getYRot(), 0);
        pegasus.finalizeSpawn(level, level.getCurrentDifficultyAt(horse.blockPosition()), MobSpawnType.CONVERSION, null);
        pegasus.takeColorsOf(horse);
        pegasus.setAge(horse.getAge());
        pegasus.setTamed(horse.isTamed());
        pegasus.setOwnerUUID(horse.getOwnerUUID());
        pegasus.setTemper(horse.getTemper());
        pegasus.getSlot(400).set(horse.getSlot(400).get().copy());
        pegasus.setBodyArmorItem(horse.getBodyArmorItem().copy());
        pegasus.setCustomName(horse.getCustomName());
        pegasus.setCustomNameVisible(horse.isCustomNameVisible());
        pegasus.setNoAi(horse.isNoAi());
        if (horse.isPersistenceRequired()) pegasus.setPersistenceRequired();
        pegasus.setHealth(pegasus.getMaxHealth() * horse.getHealth() / horse.getMaxHealth());

        Entity rider = horse.getFirstPassenger();
        Entity holder = horse.getLeashHolder();
        if (holder != null) horse.dropLeash(true, false);
        horse.ejectPassengers();
        horse.discard();
        level.addFreshEntity(pegasus);
        if (holder != null) pegasus.setLeashedTo(holder, true);
        if (rider != null) rider.startRiding(pegasus, true);

        for (BlockPos rune : runes) {
            level.removeBlock(rune, false);
            level.sendParticles(ParticleTypes.ENCHANT, rune.getX() + 0.5, rune.getY() + 0.8, rune.getZ() + 0.5, 20, 0.3, 0.4, 0.3, 0.6);
        }
        level.sendParticles(ParticleTypes.END_ROD, pegasus.getX(), pegasus.getY() + 1, pegasus.getZ(), 40, 0.6, 0.8, 0.6, 0.08);
        level.playSound(null, pegasus.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.2f, 0.8f);
        level.playSound(null, pegasus.blockPosition(), SoundEvents.HORSE_ANGRY, SoundSource.NEUTRAL, 1f, 1.2f);
    }

    private RuneCircle() {
    }
}
