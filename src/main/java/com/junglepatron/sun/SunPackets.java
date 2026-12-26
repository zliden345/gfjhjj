package com.junglepatron.sun;

import com.junglepatron.JungleMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public final class SunPackets {
    public record Heat(boolean active) implements CustomPayload {
        public static final Id<Heat> ID = new Id<>(JungleMod.id("heat"));
        public static final PacketCodec<RegistryByteBuf, Heat> CODEC =
            PacketCodec.tuple(PacketCodecs.BOOLEAN, Heat::active, Heat::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record Worn(int entity, int mask) implements CustomPayload {
        public static final Id<Worn> ID = new Id<>(JungleMod.id("worn"));
        public static final PacketCodec<RegistryByteBuf, Worn> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, Worn::entity, PacketCodecs.VAR_INT, Worn::mask, Worn::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }
}
