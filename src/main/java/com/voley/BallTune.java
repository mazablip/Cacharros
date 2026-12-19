package com.voley;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * Ajustes de física de una pelota. Seis valores de 0 a 100 (50 = normal):
 * [saque: peso, suelo, aire, remate: peso, suelo, aire].
 */
public record BallTune(List<Integer> v) {
    public static final int N = 6;
    public static final int SERVE = 0;
    public static final int SPIKE = 1;
    public static final int WEIGHT = 0;
    public static final int SLIDE = 1;
    public static final int AIR = 2;
    public static final BallTune DEFAULT = new BallTune(List.of(50, 50, 50, 50, 50, 50));

    public static final Codec<BallTune> CODEC = Codec.INT.listOf().xmap(BallTune::fix, BallTune::v);
    public static final StreamCodec<ByteBuf, BallTune> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).map(BallTune::fix, BallTune::v);

    public static BallTune fix(List<Integer> list) {
        if (list.size() != N) return DEFAULT;
        List<Integer> out = new ArrayList<>(N);
        for (int i : list) out.add(Mth.clamp(i, 0, 100));
        return new BallTune(List.copyOf(out));
    }

    public static BallTune of(int[] values) {
        List<Integer> out = new ArrayList<>(N);
        for (int i = 0; i < N; i++) out.add(values[i]);
        return fix(out);
    }

    public boolean isDefault() {
        return v.equals(DEFAULT.v);
    }

    public int[] toArray() {
        int[] a = new int[N];
        for (int i = 0; i < N; i++) a[i] = v.get(i);
        return a;
    }

    public static int index(int profile, int param) {
        return profile * 3 + param;
    }

    /** Multiplicador de gravedad: 0 -> x0.25, 50 -> x1, 100 -> x4. */
    public static double gravity(int value) {
        return Math.pow(2, (value - 50) / 25.0);
    }

    /** Rozamiento por tick en el suelo: 0 -> 0.60 (se frena enseguida), 50 -> 0.94, 100 -> 0.995 (resbala muchísimo). */
    public static double friction(int value) {
        return value <= 50 ? 0.60 + 0.34 * value / 50.0 : 0.94 + 0.055 * (value - 50) / 50.0;
    }

    /** Factor de velocidad por tick en el aire: 0 -> 1.0 (sin freno), 50 -> 0.99, 100 -> 0.85. */
    public static double drag(int value) {
        return value <= 50 ? 1.0 - 0.01 * value / 50.0 : 0.99 - 0.14 * (value - 50) / 50.0;
    }

    /** Rebote vertical: las pelotas pesadas rebotan menos. */
    public static double bounce(double gravityFactor) {
        return Math.min(0.9, Math.max(0.45, 0.72 * Math.pow(gravityFactor, -0.25)));
    }

    /** Las pelotas grandes frenan más en el aire. */
    public static double sizeDrag(double drag, int sizeLevel) {
        return Math.pow(drag, 1 + sizeLevel * 0.25);
    }

    /**
     * Trayectoria de un golpe de prueba (velocidad 1,0 a 45 grados) con la misma física que la pelota:
     * puntos {x, y} en bloques, con rebotes y rodadura hasta pararse.
     */
    public static java.util.List<double[]> flight(int[] t, int profile, int sizeLevel) {
        double wg = gravity(t[index(profile, WEIGHT)]);
        double fr = friction(t[index(profile, SLIDE)]);
        double dr = sizeDrag(drag(t[index(profile, AIR)]), sizeLevel);
        double rest = bounce(wg);
        double speed = 1.0 / Math.sqrt(wg);
        double vx = speed * Math.cos(Math.PI / 4);
        double vy = speed * Math.sin(Math.PI / 4);
        double x = 0;
        double y = 0.5;
        java.util.List<double[]> out = new java.util.ArrayList<>();
        out.add(new double[]{x, y});
        for (int tick = 0; tick < 400; tick++) {
            boolean ground = y <= 1e-6;
            vy -= 0.045 * wg;
            if (ground) {
                vx *= fr;
            } else {
                vx *= dr;
                vy *= dr;
            }
            x += vx;
            y += vy;
            if (y < 0) {
                y = 0;
                if (vy < 0) {
                    vy = -vy * rest;
                    if (vy < 0.07) vy = 0;
                }
            }
            out.add(new double[]{x, y});
            if (ground && Math.abs(vx) < 0.004 && vy == 0) break;
        }
        return out;
    }
}
