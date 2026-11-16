package com.spider.mtgcard.client.ui;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import java.util.Map;
import java.util.LinkedHashMap;
public final class CounterIconColors {
    private static final com.spider.mtgcard.util.DeferredTextureCache<String,ResourceLocation> CACHE = new com.spider.mtgcard.util.DeferredTextureCache<>();
    private static final Map<ResourceLocation,ResourceLocation> SOURCES = new LinkedHashMap<>();
    private static long nextTextureId;
    public static ResourceLocation sourceOf(ResourceLocation id) { return SOURCES.getOrDefault(id,id); }
    private CounterIconColors() {}
    private static int swapRedBlue(int p) { return (p&0xFF00FF00)|((p&255)<<16)|((p>>>16)&255); }

    /** Disconnects may occur while a frame still refers to these textures. */
    public static void clear() { CACHE.clear(); }

    public static void finishFrame() {
        var retired=CACHE.finishFrame(2048);
        if(retired.isEmpty())return;
        var textures=Minecraft.getInstance().getTextureManager();
        Runnable release=()->retired.forEach(id->{SOURCES.remove(id);textures.release(id);});
        release.run();
    }

    public static ResourceLocation recolored(ResourceLocation src, int swapRgb) {
        swapRgb &= 0xFFFFFF;
        if (swapRgb == 0xFF0000) return src; // no-op

        String k = src.toString() + "|swap:" + String.format("%06X", swapRgb);
        ResourceLocation cached = CACHE.get(k);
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
                int pixel=swapRedBlue(img.getPixelRGBA(x,y));
                int tinted=com.spider.mtgcard.util.CounterColorMath.recolor(pixel,swapRgb);
                img.setPixelRGBA(x,y,swapRedBlue(tinted));
            }

            String token=Long.toUnsignedString(nextTextureId++);
            var tex = new net.minecraft.client.renderer.texture.DynamicTexture(img);
            // img is owned by texture now

            var tm = Minecraft.getInstance().getTextureManager();

            // path must be lowercase-ish and valid for ResourceLocations
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("mtgcard", "dynamic/counter_color/" + token);

            // registers (and replaces if already registered)
            tm.register(id, tex);

            CACHE.put(k, id);
            SOURCES.put(id,src);
            return id;

        } catch (Exception e) {
            return src;
        }
    }

}
