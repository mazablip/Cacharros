package com.voley;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.TryFindWaterGoal;
import net.minecraft.world.entity.animal.Dolphin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Delfín jugador: solo juega dentro del agua. Cuando la pelota se acerca nada hasta el punto de la superficie
 * más cercano a donde va a caer, salta si hace falta y la devuelve con el morro hacia el jugador.
 */
public class VoleyDolphin extends Dolphin {
    /** Golpes dados (para pruebas y estadísticas). */
    public int hits;
    private int cooldown;

    public VoleyDolphin(EntityType<? extends Dolphin> type, Level level) {
        super(type, level);
        setCanPickUpLoot(false);
    }

    public static AttributeSupplier.Builder attributes() {
        return Dolphin.createAttributes();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new PlayBallGoal(this));
        goalSelector.addGoal(1, new TryFindWaterGoal(this));
        goalSelector.addGoal(2, new RandomSwimmingGoal(this, 1.0, 40));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    /** En una piscina pequeña no hay donde subir a respirar: aguanta bajo el agua. */
    @Override
    public void baseTick() {
        super.baseTick();
        if (isAlive()) setAirSupply(getMaxAirSupply());
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (cooldown > 0) cooldown--;
    }

    private static final class PlayBallGoal extends Goal {
        private final VoleyDolphin dolphin;
        private BallEntity ball;
        private int jumpWait;
        private int giveUp;
        private double surfaceY;

        PlayBallGoal(VoleyDolphin dolphin) {
            this.dolphin = dolphin;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean interesting(BallEntity b) {
            return b.isAlive() && b.position().distanceToSqr(dolphin.position()) < 14 * 14;
        }

        @Override
        public boolean canUse() {
            if (!dolphin.isInWater()) return false;
            List<BallEntity> balls = dolphin.level().getEntitiesOfClass(BallEntity.class, dolphin.getBoundingBox().inflate(14, 9, 14), this::interesting);
            ball = null;
            double best = Double.MAX_VALUE;
            for (BallEntity b : balls) {
                double d = b.position().distanceToSqr(dolphin.position());
                if (d < best) {
                    best = d;
                    ball = b;
                }
            }
            return ball != null;
        }

        @Override
        public boolean canContinueToUse() {
            return dolphin.isInWater() && ball != null && interesting(ball) && giveUp < 400;
        }

        @Override
        public void start() {
            giveUp = 0;
        }

        @Override
        public void stop() {
            ball = null;
            dolphin.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        /** Dónde pasará la pelota por la altura de la superficie, simulando su caída. */
        private Vec3 predict(double surfaceY) {
            Vec3 p = ball.position();
            Vec3 v = ball.getDeltaMovement();
            for (int i = 0; i < 60; i++) {
                v = new Vec3(v.x * 0.99, (v.y - 0.045) * 0.99, v.z * 0.99);
                p = p.add(v);
                if (p.y <= surfaceY + 0.8 && v.y < 0) break;
            }
            return p;
        }

        /** Columna de agua con aire encima más cercana a (x, z), buscando alrededor del delfín. */
        private BlockPos surfaceNear(double x, double z) {
            BlockPos origin = dolphin.blockPosition();
            BlockPos best = null;
            double bestDist = Double.MAX_VALUE;
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int dx = -9; dx <= 9; dx++) {
                for (int dz = -9; dz <= 9; dz++) {
                    for (int dy = -3; dy <= 3; dy++) {
                        pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                        if (!dolphin.level().getFluidState(pos).is(FluidTags.WATER) || !dolphin.level().getFluidState(pos.above()).isEmpty()) continue;
                        double d = (pos.getX() + 0.5 - x) * (pos.getX() + 0.5 - x) + (pos.getZ() + 0.5 - z) * (pos.getZ() + 0.5 - z);
                        if (d < bestDist) {
                            bestDist = d;
                            best = pos.immutable();
                        }
                    }
                }
            }
            return best;
        }

        @Override
        public void tick() {
            giveUp++;
            Level level = dolphin.level();
            dolphin.getLookControl().setLookAt(ball, 40f, 40f);
            Vec3 center = ball.position().add(0, ball.getBbHeight() / 2, 0);

            if (dolphin.tickCount % 3 == 0) {
                BlockPos here = surfaceNear(dolphin.getX(), dolphin.getZ());
                surfaceY = here != null ? here.getY() + 0.9 : dolphin.getY();
                Vec3 landing = predict(surfaceY);
                BlockPos target = surfaceNear(landing.x, landing.z);
                if (target != null) {
                    dolphin.getNavigation().moveTo(target.getX() + 0.5, target.getY() + 0.2, target.getZ() + 0.5, 1.7);
                }
            }

            // Morro: un poco por delante y por encima del centro del delfín.
            Vec3 nose = dolphin.position().add(dolphin.getLookAngle().scale(0.8)).add(0, 0.35, 0);
            double reach = 1.0 + ball.getBbWidth() / 2;
            double distance = nose.distanceTo(center);

            // Salto hacia la pelota cuando está por encima del agua y a mano.
            boolean above = center.y > surfaceY + 0.7 && dolphin.getY() > surfaceY - 1.3;
            double horizontal = Math.hypot(center.x - dolphin.getX(), center.z - dolphin.getZ());
            if (jumpWait > 0) jumpWait--;
            if (above && horizontal < 2.2 && center.y < surfaceY + 3.2 && jumpWait == 0 && dolphin.isInWater()
                    && level.getFluidState(BlockPos.containing(dolphin.getX(), dolphin.getY() + 0.9, dolphin.getZ())).isEmpty()) {
                Vec3 dir = new Vec3(center.x - dolphin.getX(), 0, center.z - dolphin.getZ()).normalize();
                dolphin.setDeltaMovement(dir.x * 0.18, 0.55, dir.z * 0.18);
                dolphin.hasImpulse = true;
                jumpWait = 14;
            }

            if (distance < reach && dolphin.cooldown == 0 && ball.getBbWidth() > 0) {
                Player player = level.getNearestPlayer(dolphin, 32);
                if (player != null) {
                    Vec3 aim = player.position().add((level.random.nextDouble() - 0.5) * 1.0, 1.0, (level.random.nextDouble() - 0.5) * 1.0);
                    ball.hitToward(aim);
                    dolphin.hits++;
                    dolphin.cooldown = 12;
                    giveUp = 0;
                    level.playSound(null, dolphin.getX(), dolphin.getY(), dolphin.getZ(), SoundEvents.DOLPHIN_PLAY, SoundSource.NEUTRAL, 1f, 1.2f);
                    if (level instanceof ServerLevel server) {
                        server.sendParticles(ParticleTypes.SPLASH, nose.x, nose.y, nose.z, 14, 0.25, 0.15, 0.25, 0.1);
                        server.sendParticles(ParticleTypes.BUBBLE_POP, nose.x, nose.y, nose.z, 6, 0.2, 0.1, 0.2, 0.02);
                    }
                }
            }
        }
    }
}
