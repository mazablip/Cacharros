package com.voley;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Buitre: solitario. Camina despacio y encorvado; al echar a volar gana altura planeando en círculos amplios, con
 * batidas lentas, y después baja en espiral. Si ve a alguien con un cuarto de vida o menos, se lanza a por él.
 */
public class Vulture extends FlyingBird {
    private static final Flight FLIGHT = new Flight(0.3, 5.5f, 12f, 3.0, 100, 1200, 0.14, 0.18, 12f, 35f);

    private static final float PREY_HEALTH = 0.25f;

    // Caza (servidor).
    private LivingEntity prey;
    private int huntTime;
    private int huntCooldown;
    private int climbing;
    private Vec3 pullUp;

    public Vulture(EntityType<? extends Vulture> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 3);
    }

    @Override
    protected Flight flight() {
        return FLIGHT;
    }

    /** En las espirales basta con pasar por encima o por debajo: la altura se va ganando por el camino. */
    @Override
    protected boolean reached(Vec3 point) {
        return Math.hypot(point.x - getX(), point.z - getZ()) < FLIGHT.arrive();
    }

    @Override
    protected int nextRest() {
        return 200 + random.nextInt(300);
    }

    @Override
    protected void registerGoals() {
        addGroundGoals(0.7);
    }

    @Override
    protected float flapAmplitude(double dy) {
        // Aletea al despegar, al trepar deprisa y al frenar; el resto del tiempo planea.
        if (state() == LANDING || airTicksSeen < 50 || dy > 0.07) return 1.1f;
        return (tickCount + getId() * 7) % 180 < 34 ? 0.9f : 0f;
    }

    @Override
    protected float flapSpeed(double dy) {
        // Batidas amplias y lentas: una cada segundo y medio.
        return state() == LANDING ? 0.35f : 0.2f;
    }

    /** Ticks en el aire según el cliente (para aletear al despegar). */
    private int airTicksSeen;

    @Override
    public void tick() {
        if (level().isClientSide) airTicksSeen = airborne() ? airTicksSeen + 1 : 0;
        super.tick();
    }

    /** Un golpe de ala por batida: al despegar, al trepar y al frenar. Planeando no suena. */
    @Override
    protected void flapNoise(boolean braking, double up) {
        if (airTime % (braking ? 18 : 31) == 1 && (braking || airTime < 50 || up > 0.07)) {
            playSound(Voley.VULTURE_FLAP, 0.6f, 0.9f + random.nextFloat() * 0.2f);
        }
    }

    @Override
    protected void leaveGround() {
        playSound(Voley.VULTURE_FLAP, 0.7f, 1f);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Voley.VULTURE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Voley.VULTURE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Voley.VULTURE_DEATH;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 260;
    }

    /** Las alas abiertas sobresalen mucho de la caja: que no desaparezcan al salir su centro de la pantalla. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(1.6, 0.4, 1.6);
    }

    /**
     * Sube en círculos hasta unos 18-24 bloques sobre el terreno y baja en espiral sobre el sitio elegido. Si tiene
     * otro buitre cerca, se va a volar lejos de él.
     */
    @Override
    public void takeOff() {
        Vec3 from = position();
        Vec3 away = awayFromOthers();
        float yaw = away == null ? getYRot() * Mth.DEG_TO_RAD : (float) Mth.atan2(-away.x, away.z);
        Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        int turn = random.nextBoolean() ? 1 : -1;
        double radius = 8 + random.nextDouble() * 4;
        Vec3 side = new Vec3(-ahead.z, 0, ahead.x).scale(turn);
        Vec3 center = from.add(side.scale(radius)).add(ahead.scale(away == null ? 3 : 18));
        double ground = loaded(center.x, center.z) ? surface(center.x, center.z) : from.y;
        double top = Math.max(from.y, ground + 18 + random.nextDouble() * 6);
        double angle = Math.atan2(from.z - center.z, from.x - center.x);

        List<Vec3> points = new ArrayList<>();
        Vec3 last = from;
        for (int i = 1, n = 16 + random.nextInt(8); i <= n; i++) {
            angle += turn * Math.PI / 4;
            last = addIfClear(points, last, center, angle, radius, Math.min(top, from.y + i * 1.7));
        }
        Vec3 near = new Vec3(center.x, Math.min(from.y, ground) + 4, center.z);
        Vec3 perch = findPerch(near);
        for (int i = 0; i < 4 && perch != null && crowded(perch); i++) perch = findPerch(near);
        if (perch != null) {
            // Espiral de bajada, cada vez más cerrada.
            double high = last.y;
            for (int i = 1; i <= 14; i++) {
                angle += turn * Math.PI / 4;
                double t = i / 14.0;
                last = addIfClear(points, last, new Vec3(perch.x, 0, perch.z), angle, Mth.lerp(t, radius, 5),
                        Mth.lerp(t, high, perch.y + 3));
            }
        }
        takeOff(points, perch);
    }

    private Vec3 addIfClear(List<Vec3> points, Vec3 last, Vec3 center, double angle, double radius, double y) {
        double x = center.x + Math.cos(angle) * radius;
        double z = center.z + Math.sin(angle) * radius;
        if (!loaded(x, z)) return last;
        Vec3 point = new Vec3(x, y, z);
        if (!clear(last, point)) return last;
        points.add(point);
        return point;
    }

    // ---------- Solitario ----------

    private List<Vulture> others(AABB area) {
        return level().getEntitiesOfClass(Vulture.class, area, v -> v != this && v.isAlive() && !v.airborne());
    }

    private boolean crowded(Vec3 spot) {
        return !others(new AABB(spot, spot).inflate(12)).isEmpty();
    }

    /** Dirección horizontal que aleja del buitre posado más cercano; null si está solo. */
    private Vec3 awayFromOthers() {
        Vulture other = others(getBoundingBox().inflate(14, 8, 14)).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (other == null) return null;
        Vec3 away = new Vec3(getX() - other.getX(), 0, getZ() - other.getZ());
        return away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize();
    }

    // ---------- Caza ----------

    /** Jugadores y mobs a los que les queda un cuarto de vida o menos. */
    public boolean isPrey(LivingEntity target) {
        if (target instanceof Vulture || !target.isAlive() || target.isInvulnerable()
                || target.getHealth() > target.getMaxHealth() * PREY_HEALTH) return false;
        if (target instanceof Player player) {
            return !player.isCreative() && !player.isSpectator() && level().getDifficulty() != Difficulty.PEACEFUL;
        }
        return target instanceof Mob;
    }

    private LivingEntity findPrey() {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(24, 32, 24), this::isPrey).stream()
                .filter(e -> clear(position(), e.position().add(0, e.getBbHeight() * 0.6, 0)))
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** Se lanza en picado, picotea, remonta unos bloques y vuelve a por la presa. */
    private void hunt() {
        huntTime++;
        if (!isPrey(prey) || distanceToSqr(prey) > 48 * 48 || huntTime > 600) {
            // Si no consigue alcanzarla, la deja un rato.
            if (huntTime > 600) huntCooldown = 400;
            prey = null;
            takeOff();
            return;
        }
        airTime++;
        fallDistance = 0;
        Vec3 target = prey.position().add(0, prey.getBbHeight() * 0.5, 0);
        if (climbing > 0) {
            climbing--;
            target = pullUp;
        }
        double flat = Math.hypot(target.x - getX(), target.z - getZ());
        double up = steer(target, (target.y - getY() - 0.3) * 1.5, 12f, Mth.clamp(flat * 0.12, 0.08, 0.36), 0.22, 0.34);
        flapNoise(false, up);
        setState(FLYING);
        if (climbing == 0 && getBoundingBox().inflate(0.4).intersects(prey.getBoundingBox())) {
            doHurtTarget(prey);
            climbing = 35;
            float yaw = getYRot() * Mth.DEG_TO_RAD;
            pullUp = prey.position().add(-Mth.sin(yaw) * 6, 5, Mth.cos(yaw) * 6);
        }
    }

    public LivingEntity prey() {
        return prey;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (huntCooldown > 0) huntCooldown--;
        if (prey == null && huntCooldown == 0 && tickCount % 10 == 0) {
            prey = findPrey();
            huntTime = 0;
            climbing = 0;
            if (prey != null && !airborne()) takeOff(List.of(), null);
        }
        if (prey != null) {
            hunt();
            return;
        }
        if (airborne()) {
            fly();
            return;
        }
        boolean scared = tickCount % 5 == 0 && level().getNearestPlayer(getX(), getY(), getZ(), 4.0,
                EntitySelector.NO_CREATIVE_OR_SPECTATOR.and(p -> !p.isShiftKeyDown())) != null;
        // No comparte sitio: de dos buitres juntos, uno se va.
        boolean company = tickCount % 40 == 0
                && others(getBoundingBox().inflate(10, 6, 10)).stream().anyMatch(v -> v.getId() < getId());
        if (scared || company || isInWater() || (!onGround() && fallDistance > 1.5f) || --rest <= 0) takeOff();
    }
}
