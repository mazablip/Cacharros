package com.cacharros;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Ticks que le quedan al tiempo detenido (0 = terminado). */
public record SandevistanStatePayload(int remaining, int total) implements CustomPacketPayload {
    public static final Type<SandevistanStatePayload> TYPE = new Type<>(Cacharros.id("sandevistan_estado"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SandevistanStatePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SandevistanStatePayload::remaining,
            ByteBufCodecs.VAR_INT, SandevistanStatePayload::total, SandevistanStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
