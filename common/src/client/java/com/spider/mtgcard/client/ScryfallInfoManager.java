package com.spider.mtgcard.client;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.minecraft.nbt.CompoundTag;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ScryfallInfoManager {
    private ScryfallInfoManager() {}

    private static final Gson GSON = new Gson();
    private static final long TTL_MS = 15 * 60 * 1000L;
    private static final ConcurrentHashMap<String, Entry> CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Long> IN_FLIGHT = new ConcurrentHashMap<>();

    private static final java.util.Set<String> FETCHING = ConcurrentHashMap.newKeySet();

    public static void registerClient() {
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(
                com.spider.mtgcard.net.ScryfallInfoPackets.Response.ID,
                (payload, ctx) -> ctx.client().execute(() -> acceptResponse(payload)));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register(
                (handler, client) -> clearSession());
    }

    public static void clearSession() {
        CACHE.clear();
        IN_FLIGHT.clear();
        FETCHING.clear();
    }

    public static void acceptResponse(com.spider.mtgcard.net.ScryfallInfoPackets.Response payload) {
        if (!FETCHING.contains(payload.cardId())) return;
        try {
            JsonObject root = GSON.fromJson(payload.json(), JsonObject.class);
            if (root != null && root.has("prices")) {
                if (CACHE.size() >= 2048) CACHE.clear();
                CACHE.put(payload.cardId(), Entry.fromScryfall(root));
            }
        } catch (RuntimeException ignored) {
        } finally {
            FETCHING.remove(payload.cardId());
            IN_FLIGHT.put(payload.cardId(), System.currentTimeMillis() + 30_000);
        }
    }

    public static Entry getCached(String id) {
        return id == null ? null : CACHE.get(id);
    }

    public static void ensureFresh(String id) {
        Entry cached = getCached(id);
        if (cached == null || !cached.isFresh()) request(id);
    }

    /** Recheck with the server; all players share the server's freshness window. */
    public static void forceRefresh(String id) { ensureFresh(id); }

    public static boolean isFetching(String id) {
        Long until = id == null ? null : IN_FLIGHT.get(id);
        // Requests time out after three minutes (including upstream throttle/backoff).
        return until != null && until > System.currentTimeMillis() && FETCHING.contains(id);
    }

    private static void request(String id) {
        if (id == null || id.isBlank()) return;
        try { if (!java.util.UUID.fromString(id).toString().equals(id)) return; }
        catch (IllegalArgumentException e) { return; }
        var networking = com.spider.mtgcard.net.ScryfallInfoPackets.Request.ID;
        if (!net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(networking)) return;
        long now = System.currentTimeMillis();
        if (IN_FLIGHT.getOrDefault(id, 0L) > now) return;
        if (IN_FLIGHT.size() >= 2048) IN_FLIGHT.entrySet().removeIf(entry -> {
            if (entry.getValue() > now) return false;
            FETCHING.remove(entry.getKey());
            return true;
        });
        if (IN_FLIGHT.size() >= 2048) return;
        IN_FLIGHT.put(id, now + 180_000);
        FETCHING.add(id);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
                new com.spider.mtgcard.net.ScryfallInfoPackets.Request(id));
    }

    public static final class Entry {
        public final long fetchedAtMs;
        public final String usd, usdFoil, usdEtched, eur, eurFoil, tix;
        public final Map<String, String> legalities;

        private Entry(long fetchedAtMs,
                      String usd, String usdFoil, String usdEtched,
                      String eur, String eurFoil, String tix,
                      Map<String, String> legalities) {
            this.fetchedAtMs = fetchedAtMs;
            this.usd = usd;
            this.usdFoil = usdFoil;
            this.usdEtched = usdEtched;
            this.eur = eur;
            this.eurFoil = eurFoil;
            this.tix = tix;
            this.legalities = legalities;
        }

        public boolean isFresh() {
            return (System.currentTimeMillis() - fetchedAtMs) <= TTL_MS;
        }

        public static Entry blank() {
            long now = System.currentTimeMillis();
            return new Entry(now, "—","—","—","—","—","—", new ConcurrentHashMap<>());
        }

        public static Entry fromLocalMeta(CompoundTag meta) {
            if (meta == null) return blank();

            long now = System.currentTimeMillis();
            String usd = readMetaPrice(meta, "usd", "price_usd", "price");
            String usdFoil = readNestedMetaPrice(meta, "usd_foil", "usdFoil");
            String usdEtched = readNestedMetaPrice(meta, "usd_etched", "usdEtched");
            String eur = readNestedMetaPrice(meta, "eur");
            String eurFoil = readNestedMetaPrice(meta, "eur_foil", "eurFoil");
            String tix = readNestedMetaPrice(meta, "tix");

            Map<String, String> legalities = new ConcurrentHashMap<>();
            meta.getCompound("legalities").ifPresent(legs -> {
                for (String key : legs.keySet()) {
                    String value = legs.getString(key).orElse("");
                    if (!value.isBlank()) legalities.put(key, value);
                }
            });

            return new Entry(now, usd, usdFoil, usdEtched, eur, eurFoil, tix, legalities);
        }

        private static String readPrice(JsonObject prices, String key) {
            if (prices == null) return "—";
            if (!prices.has(key) || prices.get(key).isJsonNull()) return "—";
            String s = prices.get(key).getAsString();
            return (s == null || s.isBlank()) ? "—" : s;
        }

        private static String readMetaPrice(CompoundTag meta, String... keys) {
            if (meta == null || keys == null) return "â€”";

            for (String key : keys) {
                String direct = readMetaScalar(meta, key);
                if (!direct.equals("â€”")) return direct;
            }
            return readNestedMetaPrice(meta, keys);
        }

        private static String readNestedMetaPrice(CompoundTag meta, String... keys) {
            if (meta == null || keys == null) return "â€”";
            for (String compoundKey : new String[]{"prices", "price"}) {
                CompoundTag prices = meta.getCompound(compoundKey).orElse(null);
                if (prices == null) continue;
                for (String key : keys) {
                    String value = readMetaScalar(prices, key);
                    if (!value.equals("â€”")) return value;
                }
            }
            return "â€”";
        }

        private static String readMetaScalar(CompoundTag tag, String key) {
            if (tag == null || key == null || key.isBlank()) return "â€”";

            String value = tag.getString(key).orElse("").trim();
            if (!value.isBlank()) return value;

            var d = tag.getDouble(key);
            if (d.isPresent()) return String.format(java.util.Locale.ROOT, "%.2f", d.get());

            var i = tag.getInt(key);
            if (i.isPresent()) return String.valueOf(i.get());

            return "â€”";
        }

        public static Entry fromScryfall(JsonObject root) {
            long now = System.currentTimeMillis();

            JsonObject prices = root.has("prices") && root.get("prices").isJsonObject()
                    ? root.getAsJsonObject("prices")
                    : null;

            String usd = readPrice(prices, "usd");
            String usdFoil = readPrice(prices, "usd_foil");
            String usdEtched = readPrice(prices, "usd_etched");
            String eur = readPrice(prices, "eur");
            String eurFoil = readPrice(prices, "eur_foil");
            String tix = readPrice(prices, "tix");

            Map<String, String> legalities = new ConcurrentHashMap<>();
            if (root.has("legalities") && root.get("legalities").isJsonObject()) {
                JsonObject legs = root.getAsJsonObject("legalities");
                for (var e : legs.entrySet()) {
                    if (e.getValue() != null && !e.getValue().isJsonNull()) {
                        legalities.put(e.getKey(), e.getValue().getAsString());
                    }
                }
            }

            return new Entry(now, usd, usdFoil, usdEtched, eur, eurFoil, tix, legalities);
        }
    }
}
