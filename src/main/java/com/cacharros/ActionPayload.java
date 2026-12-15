package com.cacharros;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Rugido o tonel pedido por el jinete. */
public record ActionPayload(byte action) implements CustomPacketPayload {
    public static final Type<ActionPayload> TYPE = new Type<>(Cacharros.id("accion"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> CODEC =
            ByteBufCodecs.BYTE.map(ActionPayload::new, ActionPayload::action).cast();

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
