package com.spider.mtgcard.client;

import com.spider.mtgcard.client.dice.DiceClientHooks;
import com.spider.mtgcard.client.java.CardArtManager;
import com.spider.mtgcard.client.render.CardItemRenderer;
import com.spider.mtgcard.registry.ModRegistry;

public final class ClientEntrypoints {
    public static void init() {
        // all client-only setup lives here
        CardArtManager.init();
        net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, ModRegistry.id("card"), CardItemRenderer.Unbaked.MAP_CODEC);
        DiceClientHooks.init();
    }
    private ClientEntrypoints() {}
}
