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
    private java.util.UUID netId;
    /** Marca de la única pelota a la que juega (null: a cualquiera). */
    private java.util.UUID ballId;
    private BlockPos lastWater;
    private int lastWaterTick;

    /** Red que el delfín debe superar al devolver la pelota (null = sin red). */
    public NetEntity net() {
        if (netId == null || !(level() instanceof ServerLevel server)) return null;
        return server.getEntity(netId) instanceof NetEntity net && net.isAlive() ? net : null;
    }

    /** Agua hacia la que vuelve si está varado (solo para pruebas y depuración). */
    public BlockPos returnTarget;

    public java.util.UUID netId() {
        return netId;
    }

    public void setNet(java.util.UUID id) {
        netId = id;
    }

    public java.util.UUID ballId() {
        return ballId;
    }

    public void setBall(java.util.UUID mark) {
        ballId = mark;
    }

    /** A quién se la pasa: quien lleve su campanilla y esté cerca; si no hay nadie, el jugador más cercano. */
    public Player partner() {
        Player holder = level().getNearestPlayer(getX(), getY(), getZ(), 32,
                p -> !p.isSpectator() && BellItem.carries((Player) p, getUUID()));
        return holder != null ? holder : level().getNearestPlayer(this, 32);
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (netId != null) tag.putUUID("Net", netId);
        if (ballId != null) tag.putUUID("Ball", ballId);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        netId = tag.hasUUID("Net") ? tag.getUUID("Net") : null;
        ballId = tag.hasUUID("Ball") ? tag.getUUID("Ball") : null;
    }

    public VoleyDolphin(EntityType<? extends Dolphin> type, Level level) {
        super(type, level);
        setCanPickUpLoot(false);
    }

    public static AttributeSupplier.Builder attributes() {
        return Dolphin.createAttributes();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new ReturnToWaterGoal(this));
        goalSelector.addGoal(1, new PlayBallGoal(this));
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
        if (isInWater()) {
            lastWaterTick = tickCount;
            if (tickCount % 10 == 0) lastWater = blockPosition();
        } else if (!onGround() && lastWater != null && !level().isClientSide) {
            // En el aire fuera del agua: se orienta hacia el agua para caer dentro.
            double dx = lastWater.getX() + 0.5 - getX();
            double dz = lastWater.getZ() + 0.5 - getZ();
            double len = Math.hypot(dx, dz);
            if (len > 1.5 && !level().getFluidState(blockPosition().below()).is(FluidTags.WATER)
                    && !level().getFluidState(blockPosition().below(2)).is(FluidTags.WATER)) {
                setDeltaMovement(getDeltaMovement().add(dx / len * 0.025, 0, dz / len * 0.025));
            }
        }
    }

    /** Si queda varado en tierra, busca el agua más cercana y avanza a saltos hasta meterse. */
    private static final class ReturnToWaterGoal extends Goal {
        private final VoleyDolphin dolphin;
        private BlockPos target;
        private int hop;
        private int stuck;

        ReturnToWaterGoal(VoleyDolphin dolphin) {
            this.dolphin = dolphin;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        private BlockPos findWater() {
            BlockPos origin = dolphin.blockPosition();
            BlockPos best = null;
            double bestDist = Double.MAX_VALUE;
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int dx = -16; dx <= 16; dx++) {
                for (int dz = -16; dz <= 16; dz++) {
                    for (int dy = -8; dy <= 4; dy++) {
                        pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                        if (!dolphin.level().getFluidState(pos).is(FluidTags.WATER)) continue;
                        double d = dx * dx + dz * dz + dy * dy * 2.0;
                        if (d < bestDist) {
                            bestDist = d;
                            best = pos.immutable();
                        }
                    }
                }
            }
            return best != null ? best : dolphin.lastWater;
        }

        @Override
        public boolean canUse() {
            // Varado: lleva un rato fuera del agua (un salto normal no cuenta) y no está sobre agua.
            // No exige onGround: sobre tierra un delfín rebota y casi nunca está apoyado al comprobar.
            if (dolphin.isInWater() || dolphin.isPassenger() || dolphin.tickCount - dolphin.lastWaterTick < 40) return false;
            BlockPos pos = dolphin.blockPosition();
            for (int dy = 0; dy <= 3; dy++) {
                if (dolphin.level().getFluidState(pos.below(dy)).is(FluidTags.WATER)) return false;
            }
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return !dolphin.isInWater() && target != null && stuck < 600;
        }

        @Override
        public void start() {
            target = findWater();
            dolphin.returnTarget = target;
            hop = 0;
            stuck = 0;
        }

        @Override
        public void stop() {
            target = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            stuck++;
            if (target == null) return;
            if (stuck % 60 == 0) target = findWater();
            dolphin.returnTarget = target;
            double dx = target.getX() + 0.5 - dolphin.getX();
            double dz = target.getZ() + 0.5 - dolphin.getZ();
            double len = Math.max(0.001, Math.hypot(dx, dz));
            float yaw = (float) (net.minecraft.util.Mth.atan2(dz, dx) * 57.29578 - 90.0);
            dolphin.setYRot(yaw);
            dolphin.yBodyRot = yaw;
            dolphin.yHeadRot = yaw;
            if (hop > 0) hop--;
            double speed = Math.min(0.34, 0.12 + len * 0.05);
            net.minecraft.world.phys.Vec3 v = dolphin.getDeltaMovement();
            if (dolphin.onGround()) {
                // En tierra el delfín rebota solo (aleteo al azar): cada tick se fija el rumbo y, cada 9, el salto.
                double up = hop == 0 ? 0.42 : v.y;
                if (hop == 0) hop = 9;
                dolphin.setDeltaMovement(dx / len * speed, up, dz / len * speed);
                dolphin.hasImpulse = true;
            } else {
                // En el aire se corrige el rumbo hacia el agua sin pasar de la velocidad de salto.
                double nx = v.x + dx / len * 0.05;
                double nz = v.z + dz / len * 0.05;
                double h = Math.hypot(nx, nz);
                if (h > 0.34) {
                    nx *= 0.34 / h;
                    nz *= 0.34 / h;
                }
                dolphin.setDeltaMovement(nx, v.y, nz);
                dolphin.hasImpulse = true;
            }
        }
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
            return b.isAlive() && (dolphin.ballId == null || dolphin.ballId.equals(b.mark()))
                    && b.position().distanceToSqr(dolphin.position()) < 14 * 14;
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
                Player player = dolphin.partner();
                if (player != null) {
                    Vec3 aim = player.position().add((level.random.nextDouble() - 0.5) * 1.0, 1.0, (level.random.nextDouble() - 0.5) * 1.0);
                    ball.hitToward(aim, dolphin.net());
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
