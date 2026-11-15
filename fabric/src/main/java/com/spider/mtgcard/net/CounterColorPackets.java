package com.spider.mtgcard.net;

import com.spider.mtgcard.life.LifePointBlockEntity;
import com.spider.mtgcard.util.CounterColorData;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import java.util.UUID;

public final class CounterColorPackets {
    private CounterColorPackets() {}
    public record LifeColor(BlockPos pos, String key, int rgb) implements CustomPacketPayload {
        public static final Type<LifeColor> ID = new Type<>(ResourceLocation.fromNamespaceAndPath("mtgcard", "counter_life_color"));
        public static final StreamCodec<RegistryFriendlyByteBuf, LifeColor> CODEC = StreamCodec.ofMember(
            (p,b) -> {b.writeBlockPos(p.pos());b.writeUtf(p.key(),32);b.writeInt(p.rgb());},
            b -> new LifeColor(b.readBlockPos(),b.readUtf(32),b.readInt()));
        @Override public Type<? extends CustomPacketPayload> type(){return ID;}
    }
    /** Negative entity ID targets a held card. Display updates identify both host and selected card. */
    public record CardColor(int hand, int entityId, UUID hostId, UUID cardId, String key, int rgb) implements CustomPacketPayload {
        public static final Type<CardColor> ID = new Type<>(ResourceLocation.fromNamespaceAndPath("mtgcard", "counter_card_color"));
        public static final StreamCodec<RegistryFriendlyByteBuf, CardColor> CODEC = StreamCodec.ofMember(
            (p,b) -> {b.writeVarInt(p.hand());b.writeVarInt(p.entityId());b.writeUUID(p.hostId());b.writeUUID(p.cardId());b.writeUtf(p.key(),32);b.writeInt(p.rgb());},
            b -> new CardColor(b.readVarInt(),b.readVarInt(),b.readUUID(),b.readUUID(),b.readUtf(32),b.readInt()));
        @Override public Type<? extends CustomPacketPayload> type(){return ID;}
    }
    public static void registerTypes() {
        PayloadTypeRegistry.playC2S().register(LifeColor.ID, LifeColor.CODEC);
        PayloadTypeRegistry.playC2S().register(CardColor.ID, CardColor.CODEC);
    }
    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(LifeColor.ID, (p,ctx) -> ctx.server().execute(() -> handleLife(p,ctx.player())));
        ServerPlayNetworking.registerGlobalReceiver(CardColor.ID, (p,ctx) -> ctx.server().execute(() -> handleCard(p,ctx.player())));
    }
    public static void handleLife(LifeColor p, ServerPlayer player) {
        String key = normalize(p.key());
        if (key.isEmpty() || !(player.level() instanceof ServerLevel level)) return;
        if (!level.hasChunkAt(p.pos()) || player.distanceToSqr(p.pos().getX()+0.5,p.pos().getY()+0.5,p.pos().getZ()+0.5)>4096) return;
        if (level.getBlockEntity(p.pos()) instanceof LifePointBlockEntity lp && lp.getCounters().containsKey(key)) lp.setCounterColor(key,p.rgb());
    }
    public static void handleCard(CardColor p, ServerPlayer player) {
        String key = normalize(p.key());
        if (key.isEmpty()) return;
        if (p.entityId() >= 0) {
            if (!(player.level() instanceof ServerLevel level)) return;
            var entity=level.getEntity(p.entityId());
            if (!(entity instanceof com.spider.mtgcard.display.CardDisplayEntity display) || display.distanceToSqr(player)>64) return;
            var stack=display.getStack().copy();
            CounterColorData.write(stack,key,p.rgb());
            display.setStack(stack);
        } else {
            if (p.hand()!=0 && p.hand()!=1) return;
            var stack=player.getItemInHand(p.hand()==1?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND);
            if (!(stack.getItem() instanceof com.spider.mtgcard.item.CardItem)) return;
            CounterColorData.write(stack,key,p.rgb());
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
        }
    }
    private static String normalize(String key) {
        return key == null ? "" : key.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
