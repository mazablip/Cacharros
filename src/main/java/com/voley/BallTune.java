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

    /** Multiplicador de gravedad: 0 -> x0.5, 50 -> x1, 100 -> x2. */
    public static double gravity(int value) {
        return Math.pow(2, (value - 50) / 50.0);
    }

    /** Rozamiento por tick en el suelo: 0 -> 0.80 (se frena enseguida), 50 -> 0.94, 100 -> 0.99 (resbala mucho). */
    public static double friction(int value) {
        return value <= 50 ? 0.80 + 0.14 * value / 50.0 : 0.94 + 0.05 * (value - 50) / 50.0;
    }

    /** Factor de velocidad por tick en el aire: 0 -> 1.0 (sin freno), 50 -> 0.995, 100 -> 0.95. */
    public static double drag(int value) {
        return value <= 50 ? 1.0 - 0.005 * value / 50.0 : 0.995 - 0.045 * (value - 50) / 50.0;
    }
}
