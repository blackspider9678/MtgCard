package com.spider.mtgcard.client.ui;

import com.spider.mtgcard.client.compat.GuiGraphics;

/** Shared horizontal hue spectrum. Drawing and input use the same endpoint mapping. */
public final class ColorSpectrum {
    private ColorSpectrum() {}

    public static int colorAt(double mouseX, int x, int width) {
        float hue = (float)Math.max(0.0, Math.min(1.0, (mouseX-x)/Math.max(1,width-1)));
        return java.awt.Color.HSBtoRGB(hue,1.0f,1.0f)&0xFFFFFF;
    }

    public static void draw(GuiGraphics graphics, int x, int y, int width, int height) {
        for(int i=0;i<width;i++) {
            graphics.fill(x+i,y,x+i+1,y+height,0xFF000000|colorAt(x+i,x,width));
        }
    }
}
