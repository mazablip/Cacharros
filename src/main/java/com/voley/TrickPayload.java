package com.voley;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** El cliente del jinete pide un truco de vuelo (ver {@link PegasusTricks}). */
public record TrickPayload(int kind) implements CustomPacketPayload {
    public static final Type<TrickPayload> TYPE = new Type<>(Voley.id("trick"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TrickPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, TrickPayload::kind, TrickPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
