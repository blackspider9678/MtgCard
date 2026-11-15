package com.spider.mtgcard.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** IDs only travel to the server; callers cannot supply an external URL. */
public final class ScryfallInfoPackets {
    private ScryfallInfoPackets() {}
    public record Request(String cardId) implements CustomPacketPayload {
        public static final Type<Request> ID = new Type<>(ResourceLocation.fromNamespaceAndPath("mtgcard", "scryfall_info_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.ofMember(
                (value, buf) -> buf.writeUtf(value.cardId(), 36), buf -> new Request(buf.readUtf(36)));
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }
    public record Response(String cardId, String json) implements CustomPacketPayload {
        public static final Type<Response> ID = new Type<>(ResourceLocation.fromNamespaceAndPath("mtgcard", "scryfall_info_response"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Response> CODEC = StreamCodec.ofMember(
                (value, buf) -> { buf.writeUtf(value.cardId(), 36); buf.writeUtf(value.json(), 8192); },
                buf -> new Response(buf.readUtf(36), buf.readUtf(8192)));
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }
}
