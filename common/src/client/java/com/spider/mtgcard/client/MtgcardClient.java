package com.spider.mtgcard.client;

import com.spider.mtgcard.client.guidebook.GuideBookClientNet;
import com.spider.mtgcard.client.compat.flashback.FlashbackArtBridge;
import com.spider.mtgcard.client.hud.CardPeekHud;
import com.spider.mtgcard.client.input.ModKeybinds;
import com.spider.mtgcard.client.java.CardArtManager;
import com.spider.mtgcard.client.tooltips.CardTooltipHints;
import com.spider.mtgcard.registry.ModBlockEntities;
import com.spider.mtgcard.ModEntities;
import com.spider.mtgcard.Mtgcard;
import com.spider.mtgcard.registry.ModBlocks;
import com.spider.mtgcard.client.gui.*;
import com.spider.mtgcard.client.sleeve.SleeveClientHooks;
import com.spider.mtgcard.client.display.CardDisplayEntityRenderer;
import com.spider.mtgcard.client.render.CardDatabaseBlockEntityRenderer;

import com.spider.mtgcard.client.life.LifePointClientPackets;
import com.spider.mtgcard.client.net.*;
import com.spider.mtgcard.client.cardstore.CardStoreClientPackets;
import com.spider.mtgcard.life.LifePointRegistry;
import com.spider.mtgcard.net.ModPayloads;
import com.spider.mtgcard.screen.ModScreenHandlers;
import com.spider.mtgcard.util.ArtImageStorage;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRenderers;

public final class MtgcardClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        Mtgcard.LOGGER.info("[MtgcardClient] init");
        ArtImageStorage.ensureWebpCodecsRegistered();
        FlashbackArtBridge.init();

        // Safe early: payload types, networking receivers, screen registration, model loading plugin
        ModPayloads.registerTypes();
        ScryfallInfoManager.registerClient();
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler,client) -> com.spider.mtgcard.client.ui.CounterIconColors.clear());
        ClientEntrypoints.init();
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(
                com.spider.mtgcard.registry.ModParticles.ORBIT_GLYPH,
                net.minecraft.client.particle.EndRodParticle.Provider::new);

        // Register providers before client registries freeze.
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.CARD_DISPLAY, CardDisplayEntityRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.D6_DICE, com.spider.mtgcard.client.dice.DiceEntityRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.D4_DICE, com.spider.mtgcard.client.dice.DiceEntityRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.D8_DICE, com.spider.mtgcard.client.dice.DiceEntityRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.D10_DICE, com.spider.mtgcard.client.dice.DiceEntityRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.D12_DICE, com.spider.mtgcard.client.dice.DiceEntityRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.D20_DICE, com.spider.mtgcard.client.dice.DiceEntityRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.D100_DICE, com.spider.mtgcard.client.dice.DiceEntityRenderer::new);

        BlockEntityRenderers.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, ModBlockEntities.DISPLAY_BLOCK,
                com.spider.mtgcard.client.displayblock.DisplayBlockEntityRenderer::new
        );
        BlockEntityRenderers.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, ModBlockEntities.CARD_DB, CardDatabaseBlockEntityRenderer::new);

        BlockEntityRenderers.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                ModBlockEntities.DECK_CONTROL,
                com.spider.mtgcard.client.deckcontrol.DeckControlEntityRenderer::new
        );

        CustomImportClientPackets.registerClientReceivers();
        ArtClientPackets.registerClientReceivers();
        CustomCardClientPackets.registerClientReceivers();
        DBClientPackets.registerClientReceivers();
        ModNetworkingClient.initClient();
        LifePointClientPackets.register();
        DeckControlClientNetworking.register();
        CardStoreClientPackets.registerClient();
        CardStoreClientNetworking.register();
        CardDisplayClientPackets.registerClientReceivers();

        MenuScreens.register(BuiltInClientRegistries.MENU_SCREEN, ModScreenHandlers.DECKBOX, DeckboxScreen::new);
        MenuScreens.register(BuiltInClientRegistries.MENU_SCREEN, ModScreenHandlers.CARD_DB, CardDatabaseScreen::new);
        MenuScreens.register(BuiltInClientRegistries.MENU_SCREEN, ModScreenHandlers.DECKCONTROL, DeckControlScreen::new);
        MenuScreens.register(BuiltInClientRegistries.MENU_SCREEN, ModScreenHandlers.GRAVEYARD, GraveyardScreen::new);
        MenuScreens.register(BuiltInClientRegistries.MENU_SCREEN, ModScreenHandlers.CARD_STORE, CardStoreScreen::new);
        MenuScreens.register(BuiltInClientRegistries.MENU_SCREEN, ModScreenHandlers.DICE_CUSTOMIZER, DiceCustomizerScreen::new);
        MenuScreens.register(BuiltInClientRegistries.MENU_SCREEN, ModScreenHandlers.SLEEVE_CUSTOMIZER, SleeveCustomizerScreen::new);
        SleeveClientHooks.init();

        GuideBookClientNet.init();
        ModKeybinds.init();
        CardPeekHud.init();
        CardTooltipHints.init();

        // Register HUD hooks after the client has started
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            lateClientInit();
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            CardArtManager.pumpQueue();
            FlashbackArtBridge.pumpQueue();
        });
    }

    private static void lateClientInit() {
        CardCounterHoverHud.init();
        UnpackHud.init();
        PackClientEvents.init();

        Mtgcard.LOGGER.info("[MtgcardClient] late init done");
    }
}
