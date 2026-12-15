package com.cacharros;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** Estado de animación, calculado cada tick en el cliente a partir del movimiento real. */
public final class DragonAnim {
    public static final int ROLL_TICKS = 18;
    public static final int ROAR_TICKS = 36;
    private static final int IMPACT_TICKS = 14;
    /** Valor suavizado que se puede interpolar entre ticks. */
    private static final class Value {
        float now;
        float old;

        void approach(float target, float rate) {
            old = now;
            now += (target - now) * rate;
        }

        float at(float partial) {
            return Mth.lerp(partial, old, now);
        }
    }

    private final Value fly = new Value();
    private final Value amp = new Value();
    private final Value dive = new Value();
    private final Value pitch = new Value();
    private final Value roll = new Value();
    private final Value hover = new Value();
    private final Value breath = new Value();
    private final Value sit = new Value();
    private final Value landing = new Value();
    private final Value sleep = new Value();
    private int roar;
    private int barrelTicks;
    private int rollDirection;
    private int impact;
    private int stroke;
    private double lastFall;
    private boolean wasAir;
    private float phase;
    private float phaseOld;
    private float freq = 0.25f;
    private int airTicks;

    void roar() {
        roar = ROAR_TICKS;
    }

    void startRoll(int direction) {
        barrelTicks = ROLL_TICKS;
        rollDirection = direction;
    }

    void powerStroke() {
        stroke = 12;
        phase = Mth.floor(phase / Mth.TWO_PI) * Mth.TWO_PI + Mth.HALF_PI;
        phaseOld = phase;
    }

    public float roaring(float partial) {
        return roar > 0 ? (ROAR_TICKS - roar + partial) / ROAR_TICKS : 0;
    }

    public float impact(float partial) {
        return impact > 0 ? (impact - partial) / IMPACT_TICKS : 0;
    }

    public float barrel(float partial) {
        if (barrelTicks <= 0) return 0;
        float t = Mth.clamp((ROLL_TICKS - barrelTicks + partial) / ROLL_TICKS, 0, 1);
        return rollDirection * 360 * t * t * (3 - 2 * t);
    }

    public float sleep(float partial) {
        return sleep.at(partial);
    }

    public int idleGesture(Dragon dragon, float age) {
        float t = age + dragon.getId() * 37;
        return t % 220 < 50 ? (int) (t / 220) % 4 : -1;
    }

    public float idleAmount(Dragon dragon, float age) {
        float t = (age + dragon.getId() * 37) % 220;
        return t < 50 ? Math.min(1, Mth.sin(t / 50 * Mth.PI) * 1.7f) : 0;
    }

    void tick(Dragon dragon) {
        double dx = dragon.getX() - dragon.xo;
        double dy = dragon.getY() - dragon.yo;
        double dz = dragon.getZ() - dragon.zo;
        double flat = Math.sqrt(dx * dx + dz * dz);
        boolean air = dragon.isAirborne();
        airTicks = air ? airTicks + 1 : 0;
        float turn = Mth.wrapDegrees(dragon.yBodyRot - dragon.yBodyRotO);

        boolean takingOff = air && airTicks < 20;
        boolean hovering = air && flat < 0.25;
        boolean climbing = air && dy > 0.12;
        boolean diving = air && dy < -0.35 && flat > 0.3;
        // Cerca del suelo y bajando: frena con las alas y saca las patas.
        boolean touching = air && dy < -0.02 && dy > -0.6 && flat < 0.7
                && !dragon.level().noCollision(dragon, dragon.getBoundingBox().move(0, -3.5, 0));

        float wantAmp;
        float wantFreq;
        if (!air) {
            wantAmp = 0;
            wantFreq = 0.12f;
        } else if (takingOff || climbing) {
            wantAmp = 1.25f;
            wantFreq = 0.46f;
        } else if (hovering || touching) {
            wantAmp = 1f;
            wantFreq = 0.38f;
        } else if (diving) {
            wantAmp = 0.05f;
            wantFreq = 0.15f;
        } else if ((dragon.tickCount % 110) < 45 || flat > 1.3) {
            wantAmp = 0.8f; // tandas de aleteo en crucero
            wantFreq = 0.27f;
        } else {
            wantAmp = 0.08f; // planeo
            wantFreq = 0.16f;
        }

        fly.approach(air ? 1 : 0, 0.12f);
        amp.approach(wantAmp, 0.09f);
        freq += (wantFreq - freq) * 0.1f;
        hover.approach(hovering || touching ? 1 : 0, 0.08f);
        dive.approach(diving ? 1 : 0, 0.1f);
        landing.approach(touching ? 1 : 0, 0.15f);
        float nose = air ? (float) Math.toDegrees(Math.atan2(-dy, Math.max(flat, 0.35))) : 0;
        pitch.approach(Mth.clamp(nose, -30, 55) - (touching ? 18 : 0), 0.12f);
        roll.approach(air ? Mth.clamp(turn * 8, -42, 42) : 0, 0.1f);
        breath.approach(dragon.isBreathing() ? 1 : 0, 0.25f);
        sit.approach(dragon.isInSittingPose() && !air ? 1 : 0, 0.1f);

        if (roar > 0) roar--;
        if (barrelTicks > 0) barrelTicks--;
        if (impact > 0) impact--;
        if (stroke > 0) {
            stroke--;
            amp.now = Math.max(amp.now, 1.4f);
            freq = 0.55f;
        }
        boolean night = !dragon.level().isDay();
        sleep.approach(dragon.isInSittingPose() && !air && night ? 1 : 0, 0.05f);
        if (wasAir && !air && (lastFall < -0.25 || flat > 0.5)) land(dragon);
        wasAir = air;
        lastFall = dy;
        effects(dragon, air, flat, dx, dy, dz);

        phaseOld = phase;
        phase += freq;
        // Sonido de aletazo al empezar cada bajada.
        if (amp.now > 0.45f && Mth.floor((phase - Mth.HALF_PI) / Mth.TWO_PI)
                != Mth.floor((phaseOld - Mth.HALF_PI) / Mth.TWO_PI)) {
            dragon.level().playLocalSound(dragon.getX(), dragon.getY() + 1, dragon.getZ(),
                    SoundEvents.ENDER_DRAGON_FLAP, SoundSource.NEUTRAL, amp.now * 0.9f, 1.05f, false);
        }
    }

    private void land(Dragon dragon) {
        impact = IMPACT_TICKS;
        var level = dragon.level();
        var ground = level.getBlockState(dragon.blockPosition().below());
        if (!ground.isAir()) {
            var dust = new BlockParticleOption(ParticleTypes.BLOCK, ground);
            for (int i = 0; i < 48; i++) {
                double a = i / 48.0 * Math.PI * 2;
                level.addParticle(dust, dragon.getX() + Math.cos(a) * 2.2, dragon.getY() + 0.15,
                        dragon.getZ() + Math.sin(a) * 2.2, Math.cos(a) * 3, 1, Math.sin(a) * 3);
            }
        }
        level.playLocalSound(dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.MACE_SMASH_GROUND,
                SoundSource.NEUTRAL, 0.9f, 0.7f, false);
    }

    private void effects(Dragon dragon, boolean air, double flat, double dx, double dy, double dz) {
        var level = dragon.level();
        var random = dragon.getRandom();
        float yaw = dragon.yBodyRot * Mth.DEG_TO_RAD;
        if (air && amp.now > 0.6f && !level.noCollision(dragon, dragon.getBoundingBox().move(0, -4, 0))) {
            for (int i = 0; i < 3; i++) {
                double a = random.nextDouble() * Math.PI * 2;
                level.addParticle(ParticleTypes.CLOUD, dragon.getX() + Math.cos(a) * 3, dragon.getY() - 1.5,
                        dragon.getZ() + Math.sin(a) * 3, Math.cos(a) * 0.2, 0.02, Math.sin(a) * 0.2);
            }
        }
        if (air && Math.sqrt(flat * flat + dy * dy) > 1.15) {
            double lift = 1.4 + Mth.sin(phase) * -1.6 * Math.min(1, amp.now);
            double reach = 5.2 - dive.now * 2.6;
            for (int side = -1; side <= 1; side += 2) {
                double x = dragon.getX() + Mth.cos(yaw) * reach * side + Mth.sin(yaw) * (1 + dive.now * 2);
                double z = dragon.getZ() + Mth.sin(yaw) * reach * side - Mth.cos(yaw) * (1 + dive.now * 2);
                for (int i = 0; i < 2; i++) {
                    level.addParticle(ParticleTypes.END_ROD, x - dx * i / 2, dragon.getY() + lift - dy * i / 2,
                            z - dz * i / 2, 0, 0, 0);
                }
            }
        }
        if (sleep.now > 0.8f && dragon.tickCount % 50 < 10 && dragon.tickCount % 3 == 0) {
            double x = dragon.getX() - Mth.sin(yaw) * 3.6;
            double z = dragon.getZ() + Mth.cos(yaw) * 3.6;
            level.addParticle(ParticleTypes.SMOKE, x, dragon.getY() + 0.7, z, 0, 0.03, 0);
            if (dragon.tickCount % 100 < 3) {
                level.playLocalSound(x, dragon.getY(), z, SoundEvents.FOX_SLEEP, SoundSource.NEUTRAL,
                        1f, 0.45f, false);
            }
        }
    }

    public float fly(float partial) { return fly.at(partial); }
    public float amp(float partial) { return amp.at(partial); }
    public float dive(float partial) { return dive.at(partial); }
    public float pitch(float partial) { return pitch.at(partial); }
    public float roll(float partial) { return roll.at(partial); }
    public float hover(float partial) { return hover.at(partial); }
    public float breath(float partial) { return breath.at(partial); }
    public float sit(float partial) { return sit.at(partial); }
    public float landing(float partial) { return landing.at(partial); }
    public float phase(float partial) { return Mth.lerp(partial, phaseOld, phase); }

    /** El cuerpo sube con cada bajada de alas. */
    public float bob(float partial) {
        return -Mth.cos(phase(partial)) * 0.16f * amp(partial) * fly(partial);
    }
}
