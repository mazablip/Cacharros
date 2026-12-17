package com.cacharros;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** El jugador pide activar el Sandevistan. */
public record ActivatePayload() implements CustomPacketPayload {
    public static final Type<ActivatePayload> TYPE = new Type<>(Cacharros.id("sandevistan_activar"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ActivatePayload> CODEC =
            StreamCodec.unit(new ActivatePayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
