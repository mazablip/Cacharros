package com.voley;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** El jinete del fénix pide fuego. No lleva datos: el servidor ya sabe quién monta y hacia dónde mira. */
public record PhoenixBreathPayload() implements CustomPacketPayload {
    public static final Type<PhoenixBreathPayload> TYPE = new Type<>(Voley.id("phoenix_breath"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PhoenixBreathPayload> CODEC = StreamCodec.unit(new PhoenixBreathPayload());

    @Override
    public Type<PhoenixBreathPayload> type() {
        return TYPE;
    }
}
