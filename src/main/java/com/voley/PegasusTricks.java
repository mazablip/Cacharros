package com.voley;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Trucos de vuelo: duración, elección según las teclas y empujón de cada uno. */
public final class PegasusTricks {
    public static final int ROLL_LEFT = 1, ROLL_RIGHT = 2, LOOP = 3, SPIN = 4;
    /** Tics que dura un truco y tics de espera antes de poder hacer otro. */
    public static final int LENGTH = 22;
    public static final int COOLDOWN = 12;

    private PegasusTricks() {
    }

    /** Truco según las teclas: lado = tonel hacia ese lado, adelante = rizo, nada = giro. */
    public static int kindFor(float forward, float left) {
        if (left > 0) return ROLL_LEFT;
        if (left < 0) return ROLL_RIGHT;
        return forward > 0 ? LOOP : SPIN;
    }

    private static double progress(int left) {
        return Mth.clamp(1.0 - left / (double) LENGTH, 0, 1);
    }

    /** Desplazamiento extra de este tic (bloques) para el truco indicado. */
    public static Vec3 dash(int kind, int left, Vec3 look) {
        if (kind == 0) return Vec3.ZERO;
        double p = progress(left);
        double bell = Math.sin(Math.PI * p);
        Vec3 forward = new Vec3(look.x, 0, look.z).normalize();
        Vec3 side = new Vec3(look.z, 0, -look.x).normalize();
        return switch (kind) {
            case ROLL_LEFT -> side.scale(0.55 * bell);
            case ROLL_RIGHT -> side.scale(-0.55 * bell);
            case LOOP -> forward.scale(0.3).add(0, 0.5 * Math.sin(2 * Math.PI * p), 0);
            default -> forward.scale(0.5 * bell);
        };
    }

    /** Ángulo de giro del cuerpo en grados (0-360) con suavizado, para dibujar el truco. */
    public static float angle(int left, float partialTick) {
        double p = Mth.clamp(1.0 - (left - partialTick) / LENGTH, 0, 1);
        return (float) (360.0 * p * p * (3 - 2 * p));
    }
}
