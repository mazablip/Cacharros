package com.cacharros;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** Estado de animación, calculado cada tick en el cliente a partir del movimiento real. */
public final class DragonAnim {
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
    private float phase;
    private float phaseOld;
    private float freq = 0.25f;
    private int airTicks;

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

        phaseOld = phase;
        phase += freq;
        // Sonido de aletazo al empezar cada bajada.
        if (amp.now > 0.45f && Mth.floor((phase - Mth.HALF_PI) / Mth.TWO_PI)
                != Mth.floor((phaseOld - Mth.HALF_PI) / Mth.TWO_PI)) {
            dragon.level().playLocalSound(dragon.getX(), dragon.getY() + 1, dragon.getZ(),
                    SoundEvents.ENDER_DRAGON_FLAP, SoundSource.NEUTRAL, amp.now * 0.9f, 1.05f, false);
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
