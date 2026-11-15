package com.spider.mtgcard.client.ui;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import java.util.Map;
import java.util.LinkedHashMap;
public final class CounterIconColors {
    private static final Map<String, Identifier> recolorTexCache = new LinkedHashMap<>();
    private static final Map<Identifier,Identifier> SOURCES=new LinkedHashMap<>();
    public static Identifier sourceOf(Identifier id){return SOURCES.getOrDefault(id,id);}
    private CounterIconColors() {}
    public static void clear() {
        var textures = Minecraft.getInstance().getTextureManager();
        recolorTexCache.values().forEach(textures::release);
        recolorTexCache.clear();
        SOURCES.clear();
    }
    private static boolean isKeyRedish(int r,int g,int b){return r>=140 && g<=80 && b<=80 && r>g*1.8f && r>b*1.8f;}
    public static Identifier recolored(Identifier src, int swapRgb) {
        swapRgb &= 0xFFFFFF;
        if (swapRgb == 0xFF0000) return src; // no-op

        String k = src.toString() + "|swap:" + String.format("%06X", swapRgb);
        Identifier cached = recolorTexCache.get(k);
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

            var tex = new net.minecraft.client.renderer.texture.DynamicTexture(
                    () -> "mtgcard_icon_" + Integer.toHexString(k.hashCode()),
                    img
            );
            // img is owned by texture now

            var tm = Minecraft.getInstance().getTextureManager();

            // path must be lowercase-ish and valid for Identifiers
            Identifier id = Identifier.fromNamespaceAndPath("mtgcard", "dynamic/counter_color/" + Integer.toHexString(k.hashCode()));

            // registers (and replaces if already registered)
            tm.register(id, tex);

            if (recolorTexCache.size() >= 2048) {
                String oldest = recolorTexCache.keySet().iterator().next();
                var removed=recolorTexCache.remove(oldest);
                SOURCES.remove(removed);
                tm.release(removed);
            }
            recolorTexCache.put(k, id);
            SOURCES.put(id,src);
            return id;

        } catch (Exception e) {
            return src;
        }
    }

}
