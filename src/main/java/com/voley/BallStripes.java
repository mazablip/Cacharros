package com.voley;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Colores RGB de las tres franjas de una pelota personalizada. */
public record BallStripes(int a, int b, int c) {
    public static final BallStripes DEFAULT = new BallStripes(0xFAFAFA, 0xFAFAFA, 0xFAFAFA);

    public static final Codec<BallStripes> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("a").forGetter(BallStripes::a),
            Codec.INT.fieldOf("b").forGetter(BallStripes::b),
            Codec.INT.fieldOf("c").forGetter(BallStripes::c)).apply(i, BallStripes::new));
    public static final StreamCodec<ByteBuf, BallStripes> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, BallStripes::a, ByteBufCodecs.INT, BallStripes::b, ByteBufCodecs.INT, BallStripes::c,
            BallStripes::new);

    public int get(int i) {
        return i == 0 ? a : i == 1 ? b : c;
    }
}
