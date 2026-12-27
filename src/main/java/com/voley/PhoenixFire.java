package com.voley;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/**
 * El escupitajo del fénix. A quien alcanza le deja un fuego que no se apaga hasta que se moja. No prende bloques.
 * El fuego pegajoso es una etiqueta de la entidad (se guarda con ella).
 */
public class PhoenixFire extends SmallFireball {
    public static final String TAG = "voley.fuego_fenix";

    public PhoenixFire(EntityType<? extends PhoenixFire> type, Level level) {
        super(type, level);
    }

    /** No da a quien lo lanza, ni a su montura, ni a quien vaya montado con él. */
    @Override
    protected boolean canHitEntity(Entity target) {
        Entity owner = getOwner();
        if (owner != null && (target == owner || target.getRootVehicle() == owner.getRootVehicle())) return false;
        return super.canHitEntity(target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        if (level().isClientSide || target.fireImmune()) return;
        if (target.hurt(damageSources().fireball(this, getOwner()), 3f) && target instanceof LivingEntity living) ignite(living);
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
    }

    public static void ignite(LivingEntity target) {
        if (target instanceof Player player && (player.isCreative() || player.isSpectator())) return;
        target.addTag(TAG);
        target.igniteForSeconds(6);
    }

    /** En cada tick: mantiene encendido al marcado hasta que algo lo moje o le apague el fuego. */
    public static void burnTick(LivingEntity entity) {
        if (entity.level().isClientSide || !entity.getTags().contains(TAG)) return;
        int ticks = entity.getRemainingFireTicks();
        // Sin ticks de fuego: lo han apagado (agua, caldero, poción arrojadiza...).
        if (!entity.isAlive() || ticks <= 0 || entity.isInWaterRainOrBubble() || entity.fireImmune()
                || (entity instanceof Player player && (player.isCreative() || player.isSpectator()))) {
            entity.removeTag(TAG);
            entity.clearFire();
            entity.playSound(SoundEvents.FIRE_EXTINGUISH, 0.7f, 1.2f);
        } else if (ticks <= 20) {
            // De cien en cien para no alterar el ritmo de daño (uno por segundo).
            entity.setRemainingFireTicks(ticks + 100);
        }
    }
}
