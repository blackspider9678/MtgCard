package com.spider.mtgcard.client.ui;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import java.util.Map;
import java.util.LinkedHashMap;
public final class CounterIconColors {
    private static final com.spider.mtgcard.util.DeferredTextureCache<String,Identifier> CACHE = new com.spider.mtgcard.util.DeferredTextureCache<>();
    private static final Map<Identifier,Identifier> SOURCES = new LinkedHashMap<>();
    private static long nextTextureId;
    public static Identifier sourceOf(Identifier id) { return SOURCES.getOrDefault(id,id); }
    private CounterIconColors() {}

    /** Disconnects may occur while a frame still refers to these textures. */
    public static void clear() { CACHE.clear(); }

    public static void finishFrame() {
        var retired=CACHE.finishFrame(2048);
        if(retired.isEmpty())return;
        var textures=Minecraft.getInstance().getTextureManager();
        Runnable release=()->retired.forEach(id->{SOURCES.remove(id);textures.release(id);});
        com.mojang.blaze3d.systems.RenderSystem.queueFencedTask(release);
    }

    public static Identifier recolored(Identifier src, int swapRgb) {
        swapRgb &= 0xFFFFFF;
        if (swapRgb == 0xFF0000) return src; // no-op

        String k = src.toString() + "|swap:" + String.format("%06X", swapRgb);
        Identifier cached = CACHE.get(k);
        if (cached != null) return cached;

        try {
            var rm = Minecraft.getInstance().getResourceManager();
            var resOpt = rm.getResource(src);
            if (resOpt.isEmpty()) return src;

            com.mojang.blaze3d.platform.NativeImage img;
            try (var in = resOpt.get().open()) {
                img = com.mojang.blaze3d.platform.NativeImage.read(in);
            }

            for(int y=0;y<img.getHeight();y++)for(int x=0;x<img.getWidth();x++){
                int pixel=img.getPixel(x,y);
                int tinted=com.spider.mtgcard.util.CounterColorMath.recolor(pixel,swapRgb);
                img.setPixel(x,y,tinted);
            }

            String token=Long.toUnsignedString(nextTextureId++);
            var tex = com.spider.mtgcard.client.compat.DynamicTextures.upload(
                    () -> "mtgcard_counter_icon_" + token,
                    img
            );
            // img is owned by texture now

            var tm = Minecraft.getInstance().getTextureManager();

            // path must be lowercase-ish and valid for Identifiers
            Identifier id = Identifier.fromNamespaceAndPath("mtgcard", "dynamic/counter_color/" + token);

            // registers (and replaces if already registered)
            tm.registerProvider(id, new net.minecraft.client.renderer.texture.ExternalTextureProvider(tex));

            CACHE.put(k, id);
            SOURCES.put(id,src);
            return id;

        } catch (Exception e) {
            return src;
        }
    }

}
