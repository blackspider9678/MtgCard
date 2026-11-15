package com.spider.mtgcard.client.ui;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Draws only the outer pixel boundary of an item's alpha mask, with a hollow center. */
public final class ItemSlotOutline {
    private boolean[] occupied;
    private boolean loaded;
    private static final int SIZE = 16;
    private static final int COLOR = 0xFF777777;

    public void draw(GuiGraphics graphics, ResourceLocation texture, int x, int y) {
        if (!loaded) load(texture);
        if (occupied == null) return;
        for (int py=0;py<SIZE;py++) for (int px=0;px<SIZE;px++) {
            if (boundary(occupied,SIZE,SIZE,px,py)) graphics.fill(x+px,y+py,x+px+1,y+py+1,COLOR);
        }
    }

    public static boolean boundary(boolean[] mask,int width,int height,int x,int y) {
        if (!mask[y*width+x]) return false;
        return x==0 || y==0 || x==width-1 || y==height-1
            || !mask[y*width+x-1] || !mask[y*width+x+1]
            || !mask[(y-1)*width+x] || !mask[(y+1)*width+x];
    }

    private void load(ResourceLocation texture) {
        loaded = true;
        var resource = Minecraft.getInstance().getResourceManager().getResource(texture);
        if (resource.isEmpty()) return;
        try (var stream=resource.get().open(); var image=NativeImage.read(stream)) {
            occupied = new boolean[SIZE*SIZE];
            int width=image.getWidth(),height=Math.min(width,image.getHeight());
            for (int y=0;y<SIZE;y++) for (int x=0;x<SIZE;x++) {
                int x0=x*width/SIZE,y0=y*height/SIZE;
                int x1=Math.min(width,Math.max(x0+1,(x+1)*width/SIZE));
                int y1=Math.min(height,Math.max(y0+1,(y+1)*height/SIZE));
                for(int sy=y0;sy<y1;sy++) for(int sx=x0;sx<x1;sx++) {
                    if ((image.getPixelRGBA(sx,sy)>>>24)>32) occupied[y*SIZE+x]=true;
                }
            }
        } catch (java.io.IOException ignored) {
            occupied = null;
        }
    }
}
