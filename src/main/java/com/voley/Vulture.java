package com.voley;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Buitre: camina despacio y encorvado; al echar a volar gana altura planeando en círculos amplios, casi sin aletear,
 * y después baja en espiral hasta posarse.
 */
public class Vulture extends FlyingBird {
    private static final Flight FLIGHT = new Flight(0.3, 4f, 12f, 3.0, 200, 1800, 0.12, 0.16, 12f, 35f);

    public Vulture(EntityType<? extends Vulture> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    @Override
    protected Flight flight() {
        return FLIGHT;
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
        if (state() == LANDING || airTicksSeen < 30 || dy > 0.07) return 1f;
        return (tickCount + getId() * 7) % 140 < 22 ? 0.8f : 0f;
    }

    @Override
    protected float flapSpeed(double dy) {
        return state() == LANDING ? 0.55f : 0.32f;
    }

    /** Ticks en el aire según el cliente (para aletear al despegar). */
    private int airTicksSeen;

    @Override
    public void tick() {
        if (level().isClientSide) airTicksSeen = airborne() ? airTicksSeen + 1 : 0;
        super.tick();
    }

    /** Las alas abiertas sobresalen mucho de la caja: que no desaparezcan al salir su centro de la pantalla. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(1.6, 0.4, 1.6);
    }

    /** Sube en círculos hasta unos 10-16 bloques sobre el terreno y baja en espiral sobre el sitio elegido. */
    @Override
    public void takeOff() {
        Vec3 from = position();
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        int turn = random.nextBoolean() ? 1 : -1;
        double radius = 7 + random.nextDouble() * 4;
        Vec3 side = new Vec3(-ahead.z, 0, ahead.x).scale(turn);
        Vec3 center = from.add(side.scale(radius)).add(ahead.scale(3));
        double ground = loaded(center.x, center.z) ? surface(center.x, center.z) : from.y;
        double top = Math.min(from.y + 14, Math.max(from.y + 6, ground + 10 + random.nextDouble() * 6));
        double angle = Math.atan2(from.z - center.z, from.x - center.x);

        List<Vec3> points = new ArrayList<>();
        Vec3 last = from;
        for (int i = 1, n = 12 + random.nextInt(10); i <= n; i++) {
            angle += turn * Math.PI / 4;
            last = addIfClear(points, last, center, angle, radius, Math.min(top, from.y + i * 1.6));
        }
        Vec3 perch = findPerch(new Vec3(center.x, Math.min(from.y, ground) + 4, center.z));
        if (perch != null) {
            // Espiral de bajada, cada vez más cerrada.
            for (int i = 1; i <= 8; i++) {
                angle += turn * Math.PI / 4;
                double t = i / 8.0;
                last = addIfClear(points, last, new Vec3(perch.x, 0, perch.z), angle, Mth.lerp(t, radius, 5),
                        Mth.lerp(t, last.y, perch.y + 3));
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

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (airborne()) {
            fly();
            return;
        }
        boolean scared = tickCount % 5 == 0 && level().getNearestPlayer(getX(), getY(), getZ(), 4.0,
                EntitySelector.NO_CREATIVE_OR_SPECTATOR.and(p -> !p.isShiftKeyDown())) != null;
        if (scared || isInWater() || (!onGround() && fallDistance > 1.5f) || --rest <= 0) takeOff();
    }
}
