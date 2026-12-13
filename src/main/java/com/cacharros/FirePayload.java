package com.cacharros;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** El cliente avisa de que mantiene (o suelta) la tecla de fuego. */
public record FirePayload(boolean firing) implements CustomPacketPayload {
    public static final Type<FirePayload> TYPE = new Type<>(Cacharros.id("fuego"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FirePayload> CODEC =
            ByteBufCodecs.BOOL.map(FirePayload::new, FirePayload::firing).cast();

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
