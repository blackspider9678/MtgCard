package com.spider.mtgcard.tests;

import com.google.gson.*;
import com.mojang.authlib.GameProfile;
import com.spider.mtgcard.api.DeckboxStorage;
import com.spider.mtgcard.deckbox.*;
import com.spider.mtgcard.content.pack.cache.ScryfallModels;
import com.spider.mtgcard.util.CardStackBuilders;


import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.server.network.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import java.nio.file.*;
import java.util.*;

/** Runs in a disposable Fabric dedicated server, using actual mining, loot and placement. */
@net.neoforged.fml.common.EventBusSubscriber(modid = "mtgcard")
public class DeckboxRoundTripChecks {
    private static final DeckboxRoundTripChecks INSTANCE = new DeckboxRoundTripChecks();
    @net.neoforged.bus.api.SubscribeEvent
    public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        INSTANCE.tick(event.getServer());
    }
    private int ticks;
    public void tick(net.minecraft.server.MinecraftServer server) {
            if (ticks++ == 0) {
                server.overworld().getChunkAt(new BlockPos(50, 80, 0));
                server.overworld().setChunkForced(3, 0, true);
            }
            if (ticks != 40) return;
            List<String> failures = new ArrayList<>();
            int checks = 0;
            try {
                Files.deleteIfExists(Path.of("result.txt"));
                var level = server.overworld();
                var profile = new GameProfile(UUID.randomUUID(), "DeckboxCheck");
                var player = new ServerPlayer(server, level, profile, ClientInformation.createDefault());
                player.connection = new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), player, CommonListenerCookie.createInitial(profile, false));
                var cards = loadDeck();
                require(cards.size() == 105 && cards.stream().mapToInt(ItemStack::getCount).sum() == 111, "Unexpected deck fixture");
                for (var mode : new GameType[]{GameType.SURVIVAL, GameType.CREATIVE}) {
                    player.setGameMode(mode);
                    for (var block : BuiltInRegistries.BLOCK) {
                        if (!(block instanceof DeckboxBlock)) continue;
                        if (Boolean.getBoolean("deckbox.quickChecks") && !BuiltInRegistries.BLOCK.getKey(block).getPath().equals("deckbox")) continue;
                        for (int batch = 0; batch < 3; batch++) {
                            String label = mode + " " + BuiltInRegistries.BLOCK.getKey(block) + " batch=" + batch;
                            try {
                                roundTrip(level, player, block, batch == 2 ? List.of() : cards.subList(batch * 102, Math.min(cards.size(), (batch + 1) * 102)), checks);
                                System.out.println("PASS " + label);
                            } catch (Throwable failure) {
                                failures.add(label + ": " + failure);
                                failure.printStackTrace();
                            }
                            checks++;
                        }
                    }
                }
            } catch (Throwable failure) {
                failures.add(failure.toString());
                failure.printStackTrace();
            } finally {
                String result = failures.isEmpty() ? "PASS " + checks + " cases, two moves per case, all 105 printings / 111 cards" : "FAIL " + failures.size() + " of " + checks + "\n" + String.join("\n", failures);
                System.out.println(result);
                try { Files.writeString(Path.of("result.txt"), result); } catch (Exception ignored) {}
                server.halt(false);
            }
    }

    private static List<ItemStack> loadDeck() throws Exception {
        var fixture = JsonParser.parseString(Files.readString(Path.of("deck-cards.json"))).getAsJsonObject();
        var parse = Class.forName("com.spider.mtgcard.content.pack.cache.ScryfallJson").getDeclaredMethod("parseCard", String.class);
        parse.setAccessible(true);
        Map<String, ScryfallModels.Card> models = new HashMap<>();
        for (var json : fixture.getAsJsonArray("cards")) {
            var model = (ScryfallModels.Card) parse.invoke(null, json.toString());
            models.put(model.set + "/" + model.collectorNumber, model);
        }
        List<ItemStack> cards = new ArrayList<>();
        for (var json : fixture.getAsJsonArray("rows")) {
            var row = json.getAsJsonObject();
            var model = models.get(row.get("set").getAsString() + "/" + row.get("collector_number").getAsString());
            require(model != null, "Missing printing " + row);
            var card = CardStackBuilders.buildScryfallStackFromModel(model, false);
            card.setCount(row.get("count").getAsInt());
            cards.add(card);
        }
        return cards;
    }

    private static void roundTrip(ServerLevel level, ServerPlayer player, Block block, List<ItemStack> cards, int index) throws Exception {
        var pos = new BlockPos(50, 80, 0);
        level.getChunkAt(pos);
        level.removeBlock(pos, false);
        level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).forEach(ItemEntity::discard);
        level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(pos, block.defaultBlockState(), 3);
        var box = (DeckboxBlockEntity) level.getBlockEntity(pos);
        // Fill before assigning an ID, like an existing world box being migrated on break.
        for (int slot = 0; slot < cards.size(); slot++) box.setStack(slot, cards.get(slot).copy());
        box.setRgbTint(0x123456);
        var expected = new ArrayList<ItemStack>();
        for (int slot = 0; slot < 102; slot++) expected.add(box.getStack(slot).copy());
        UUID id = null;
        for (int move = 0; move < 2; move++) {
            player.setPos(pos.getX() + 0.5, 80, pos.getZ() + 3);
            player.setItemInHand(InteractionHand.MAIN_HAND, cards.size() > 3 ? new ItemStack(Items.DIAMOND_PICKAXE) : ItemStack.EMPTY);
            require(player.gameMode.destroyBlock(pos), "Break failed");
            if (id == null) id = box.getStorageId();
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2));
            require(drops.size() == 1, "Expected one drop, got " + drops.size());
            var drop = drops.getFirst().getItem().copy();
            drops.getFirst().discard();
            var data = drop.get(DataComponents.CUSTOM_DATA);
            require(data != null && data.copyTag().getString(DeckboxStorage.ITEM_ID_KEY).orElse("").equals(id.toString()), "Lost storage ID");
            require(drop.get(DataComponents.CONTAINER) == null, "Unexpected embedded inventory");
            var stored = DeckboxStorage.load(level.getServer(), level.registryAccess(), id).orElseThrow();
            for (int slot = 0; slot < 102; slot++) require(ItemStack.matches(expected.get(slot), stored.items().get(slot)), "Disk record changed slot " + slot);
            var ops = RegistryOps.create(NbtOps.INSTANCE, level.registryAccess());
            var path = Path.of("moving-box.dat");
            NbtIo.writeCompressed((CompoundTag) ItemStack.CODEC.encodeStart(ops, drop).getOrThrow(), path);
            drop = ItemStack.CODEC.parse(ops, NbtIo.readCompressed(path, NbtAccounter.defaultQuota())).getOrThrow();
            player.setItemInHand(InteractionHand.MAIN_HAND, drop);
            drop.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos.below()).add(0, 0.5, 0), Direction.UP, pos.below(), false)));
            box = (DeckboxBlockEntity) level.getBlockEntity(pos);
            require(box != null, "Placement failed");
            require(id.equals(box.getStorageId()), "Placement changed storage ID");
            for (int slot = 0; slot < 102; slot++) require(ItemStack.matches(expected.get(slot), box.getStack(slot)), "Lost/changed slot " + slot);
            require(box.getRgbTint() == 0x123456, "Lost dye color");
        }
        level.removeBlock(pos, false);
    }

    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
