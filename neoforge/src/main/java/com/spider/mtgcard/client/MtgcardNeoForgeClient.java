package com.spider.mtgcard.client;

import com.spider.mtgcard.ModEntities;
import com.spider.mtgcard.client.deckcontrol.DeckControlEntityRenderer;
import com.spider.mtgcard.client.display.CardDisplayEntityRenderer;
import com.spider.mtgcard.client.displayblock.DisplayBlockEntityRenderer;
import com.spider.mtgcard.client.compat.flashback.FlashbackArtBridge;
import com.spider.mtgcard.client.compat.GuiGraphics;
import com.spider.mtgcard.client.gui.CardDatabaseScreen;
import com.spider.mtgcard.client.gui.CardStoreScreen;
import com.spider.mtgcard.client.gui.CustomImportScreen;
import com.spider.mtgcard.client.gui.DeckControlScreen;
import com.spider.mtgcard.client.gui.DeckboxScreen;
import com.spider.mtgcard.client.gui.DiceCustomizerScreen;
import com.spider.mtgcard.client.gui.GraveyardScreen;
import com.spider.mtgcard.client.gui.SleeveCustomizerScreen;
import com.spider.mtgcard.client.render.CardItemRenderer;
import com.spider.mtgcard.client.hud.CardPeekHud;
import com.spider.mtgcard.client.input.ModKeybinds;
import com.spider.mtgcard.client.java.CardArtManager;
import com.spider.mtgcard.client.life.LifePointFrontTextRenderer;
import com.spider.mtgcard.client.render.CardDatabaseBlockEntityRenderer;
import com.spider.mtgcard.client.render.DiceItemRenderer;
import com.spider.mtgcard.dice.DiceCustomizerPackets;
import com.spider.mtgcard.sleeve.SleeveCustomizerPackets;
import com.spider.mtgcard.registry.ModRegistry;
import com.spider.mtgcard.registry.ModBlockEntities;
import com.spider.mtgcard.screen.ModScreenHandlers;
import com.spider.mtgcard.util.ArtImageStorage;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.LoomScreen;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWDropCallback;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class MtgcardNeoForgeClient {
    private static final CardPeekHud CARD_PEEK_HUD = new CardPeekHud();
    private static GLFWDropCallback dropCallback;

    private MtgcardNeoForgeClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(MtgcardNeoForgeClient::onClientSetup);
        modBus.addListener(MtgcardNeoForgeClient::registerKeyMappings);
        modBus.addListener(MtgcardNeoForgeClient::registerMenuScreens);
        modBus.addListener(MtgcardNeoForgeClient::registerRenderers);
        modBus.addListener(MtgcardNeoForgeClient::registerSpecialModelRenderers);
        NeoForge.EVENT_BUS.addListener(MtgcardNeoForgeClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(MtgcardNeoForgeClient::onScreenInit);
        NeoForge.EVENT_BUS.addListener(MtgcardNeoForgeClient::renderCardPeekHud);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ArtImageStorage.ensureWebpCodecsRegistered();
            ScryfallInfoManager.registerClient();
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler,client) -> com.spider.mtgcard.client.ui.CounterIconColors.clear());
            FlashbackArtBridge.init();
            CardArtManager.init();
        });
    }

    private static void registerMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModScreenHandlers.DECKBOX, DeckboxScreen::new);
        event.register(ModScreenHandlers.CARD_DB, CardDatabaseScreen::new);
        event.register(ModScreenHandlers.DECKCONTROL, DeckControlScreen::new);
        event.register(ModScreenHandlers.GRAVEYARD, GraveyardScreen::new);
        event.register(ModScreenHandlers.CARD_STORE, CardStoreScreen::new);
        event.register(ModScreenHandlers.DICE_CUSTOMIZER, DiceCustomizerScreen::new);
        event.register(ModScreenHandlers.SLEEVE_CUSTOMIZER, SleeveCustomizerScreen::new);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.CARD_DISPLAY, CardDisplayEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.D4_DICE, com.spider.mtgcard.client.dice.DiceEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.D6_DICE, com.spider.mtgcard.client.dice.DiceEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.D8_DICE, com.spider.mtgcard.client.dice.DiceEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.D10_DICE, com.spider.mtgcard.client.dice.DiceEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.D12_DICE, com.spider.mtgcard.client.dice.DiceEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.D20_DICE, com.spider.mtgcard.client.dice.DiceEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.D100_DICE, com.spider.mtgcard.client.dice.DiceEntityRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.DISPLAY_BLOCK, DisplayBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.CARD_DB, CardDatabaseBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.DECK_CONTROL, DeckControlEntityRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.LIFE_POINT, LifePointFrontTextRenderer::new);
    }

    private static void registerSpecialModelRenderers(RegisterSpecialModelRendererEvent event) {
        event.register(ModRegistry.id("dice"), DiceItemRenderer.Unbaked.MAP_CODEC);
        event.register(ModRegistry.id("card"), CardItemRenderer.Unbaked.MAP_CODEC);
    }

    private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        ModKeybinds.createMappings();
        event.register(ModKeybinds.TOGGLE_CARD_PEEK);
        event.register(ModKeybinds.FLIP_CARD_FACE);
    }

    private static void renderCardPeekHud(RenderGuiEvent.Post event) {
        CARD_PEEK_HUD.onHudRender(new GuiGraphics(event.getGuiGraphics()), event.getPartialTick());
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        installDropCallback(client);
        ModKeybinds.tick(client);
        CardArtManager.pumpQueue();
        FlashbackArtBridge.pumpQueue();
    }

    private static void onScreenInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        if (!(screen instanceof LoomScreen)) {
            return;
        }

        int loomLeft = (screen.width - 176) / 2;
        int loomTop = (screen.height - 166) / 2;
        int buttonX = Math.min(screen.width - 98, loomLeft + 180);
        int buttonY = Math.max(4, loomTop + 4);

        event.addListener(Button.builder(
                Component.translatable("screen.mtgcard.dice_customizer.button"),
                button -> ClientPlayNetworking.send(new DiceCustomizerPackets.OpenDiceCustomizerC2S())
        ).bounds(buttonX, buttonY, 94, 20).build());
        event.addListener(Button.builder(
                Component.literal("Card Sleeves"),
                button -> ClientPlayNetworking.send(new SleeveCustomizerPackets.Open())
        ).bounds(buttonX, Math.max(26, loomTop + 26), 94, 20).build());
    }

    private static void installDropCallback(Minecraft client) {
        if (dropCallback != null || client == null || client.getWindow() == null) {
            return;
        }

        long handle = client.getWindow().handle();
        dropCallback = GLFWDropCallback.create((window, count, names) -> {
            List<Path> paths = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                String name = GLFWDropCallback.getName(names, i);
                if (name != null && !name.isBlank()) {
                    paths.add(Path.of(name));
                }
            }
            if (paths.isEmpty()) {
                return;
            }

            client.execute(() -> {
                Screen screen = client.gui.screen();
                if (screen instanceof CustomImportScreen customImportScreen) {
                    customImportScreen.handleFileDrop(paths);
                } else if (screen != null) {
                    screen.onFilesDrop(paths);
                }
            });
        });

        GLFW.glfwSetDropCallback(handle, dropCallback);
    }
}
