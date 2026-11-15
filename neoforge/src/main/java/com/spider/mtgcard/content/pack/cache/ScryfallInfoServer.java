package com.spider.mtgcard.content.pack.cache;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.spider.mtgcard.net.ScryfallInfoPackets;



import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import java.util.*;

/** State is confined to the server thread; HTTP uses the existing throttled worker service. */
public final class ScryfallInfoServer {
    private static final long TTL_MS = 15 * 60 * 1000L;
    private record Cached(String json, long expires) {}
    private static final class State {
        final Map<String, Cached> cache = new LinkedHashMap<>();
        final Map<String, Set<UUID>> pending = new HashMap<>();
        final Map<UUID, Long> nextRequest = new HashMap<>();
    }
    private static final Map<MinecraftServer, State> STATES = new IdentityHashMap<>();
    private ScryfallInfoServer() {}

    public static void register() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.server.ServerStoppedEvent event) -> STATES.remove(event.getServer()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) -> {
                    if (event.getEntity() instanceof ServerPlayer player) disconnect(player.server, player.getUUID());
                });
    }

    public static void handle(ScryfallInfoPackets.Request payload, ServerPlayer player) {
        request(player.server, player, payload.cardId());
    }

    public static void disconnect(MinecraftServer server, UUID player) {
        State state = STATES.get(server);
        if (state != null) {
            state.nextRequest.remove(player);
            state.pending.values().forEach(waiters -> waiters.remove(player));
        }
    }

    private static void request(MinecraftServer server, ServerPlayer player, String id) {
        // Strict canonical UUID, never a URL or path fragment.
        try { if (!UUID.fromString(id).toString().equals(id)) return; }
        catch (IllegalArgumentException e) { return; }
        State state = STATES.computeIfAbsent(server, ignored -> new State());
        long now = System.currentTimeMillis();
        UUID playerId = player.getUUID();
        if (state.nextRequest.getOrDefault(playerId, 0L) > now) {
            send(player, id, "{}");
            return;
        }
        state.nextRequest.put(playerId, now + 250);
        Cached cached = state.cache.get(id);
        if (cached != null && cached.expires() > now) {
            send(player, id, cached.json());
            return;
        }
        Set<UUID> waiters = state.pending.get(id);
        if (waiters != null) { waiters.add(playerId); return; }
        if (state.pending.size() >= 32) { send(player, id, "{}"); return; }
        waiters = new HashSet<>();
        waiters.add(playerId);
        state.pending.put(id, waiters);
        ScryfallService.supplyAsync("card info " + id, () -> {
            JsonObject source = JsonParser.parseString(ScryfallHttp.get("https://api.scryfall.com/cards/" + id)).getAsJsonObject();
            JsonObject info = new JsonObject();
            for (String key : new String[]{"prices", "legalities"}) {
                if (source.has(key) && source.get(key).isJsonObject()) info.add(key, source.get(key));
            }
            String json = info.toString();
            if (json.length() > 8192) throw new IllegalStateException("Card info too large");
            return json;
        }).whenComplete((json, error) -> server.execute(() -> {
            if (STATES.get(server) != state) return;
            String result = error == null ? json : "{}";
            state.cache.put(id, new Cached(result, System.currentTimeMillis() + (error == null ? TTL_MS : 30_000)));
            while (state.cache.size() > 2048) state.cache.remove(state.cache.keySet().iterator().next());
            Set<UUID> recipients = state.pending.remove(id);
            if (recipients != null) for (UUID recipient : recipients) {
                ServerPlayer online = server.getPlayerList().getPlayer(recipient);
                if (online != null) send(online, id, result);
            }
        }));
    }

    private static void send(ServerPlayer player, String id, String json) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new ScryfallInfoPackets.Response(id, json));
    }
}
