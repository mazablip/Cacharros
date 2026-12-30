package com.voley;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * La llamarada del fénix: un chorro que alcanza a todo lo que pille en un cono. A quien toca le deja un fuego que no
 * se apaga hasta que se moja. No prende bloques. El fuego pegajoso es una etiqueta de la entidad (se guarda con ella).
 */
public final class PhoenixFire {
    public static final String TAG = "voley.fuego_fenix";
    /** Alcance del chorro, en bloques. */
    public static final double RANGE = 15;

    private PhoenixFire() {
    }

    /** Quema lo que haya delante de la boca. No toca al fénix, a quien lo lanza, a su jinete ni a sus mascotas. */
    static void blast(LivingEntity phoenix, LivingEntity attacker, Vec3 mouth, Vec3 way, double range, float damage, boolean fire,
            java.util.function.Consumer<LivingEntity> hit) {
        AABB area = new AABB(mouth, mouth.add(way.scale(range))).inflate(4);
        for (LivingEntity target : phoenix.level().getEntitiesOfClass(LivingEntity.class, area,
                e -> e.isAlive() && e != phoenix && e != attacker && !(fire && e.fireImmune())
                        && e.getRootVehicle() != phoenix.getRootVehicle()
                        && !(e instanceof OwnableEntity pet && attacker.getUUID().equals(pet.getOwnerUUID()))
                        && !(e instanceof FlyingBird bird && attacker.getUUID().equals(bird.owner()))
                        && !(e instanceof Player player && (player.isCreative() || player.isSpectator())))) {
            Vec3 to = target.getBoundingBox().getCenter().subtract(mouth);
            double along = to.dot(way);
            if (along < -1 || along > range) continue;
            // El cono se abre según se aleja.
            if (to.subtract(way.scale(along)).length() > 0.9 + Math.max(0, along) * 0.18 + target.getBbWidth() * 0.5) continue;
            if (phoenix.level().clip(new ClipContext(mouth, target.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, phoenix)).getType() != HitResult.Type.MISS) continue;
            if (target.hurt(phoenix.damageSources().mobProjectile(phoenix, attacker), damage)) hit.accept(target);
        }
    }

    /** El aliento del alma condenada: no quema, marchita y frena. */
    public static void wither(LivingEntity target) {
        if (target instanceof Player player && (player.isCreative() || player.isSpectator())) return;
        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER, 80, 1));
        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
    }

    /** El aliento de escarcha: apaga, congela y deja casi parado. */
    public static void freeze(LivingEntity target) {
        if (target instanceof Player player && (player.isCreative() || player.isSpectator())) return;
        target.clearFire();
        target.setTicksFrozen(target.getTicksRequiredToFreeze() + 100);
        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
    }

    /** El aliento del vacío: levanta del suelo y oscurece la vista. */
    public static void abyss(LivingEntity target) {
        if (target instanceof Player player && (player.isCreative() || player.isSpectator())) return;
        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.LEVITATION, 40, 1));
        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DARKNESS, 80, 0));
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
