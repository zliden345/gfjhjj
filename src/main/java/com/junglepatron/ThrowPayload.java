package com.junglepatron;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** Клиент просит метнуть клинок (ЛКМ). */
public record ThrowPayload() implements CustomPayload {
    public static final Id<ThrowPayload> ID = new Id<>(JungleMod.id("throw"));
    public static final PacketCodec<RegistryByteBuf, ThrowPayload> CODEC = PacketCodec.unit(new ThrowPayload());

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
