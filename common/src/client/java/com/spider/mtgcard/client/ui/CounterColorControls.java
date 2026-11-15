package com.spider.mtgcard.client.ui;

import com.spider.mtgcard.client.compat.LegacyWidget;
import net.minecraft.client.Minecraft;
import com.spider.mtgcard.client.compat.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Same mana palette as the appearance editor, plus arbitrary hex and spectrum colors. */
public final class CounterColorControls {
    public static final int HEIGHT = 58;
    private static final int[] COLORS={0xF8F7F0,0x0E68AB,0x150B00,0xD3202A,0x00733E,0xB0B7C3,0x8A8A8A,0x0A0A0A};
    private static final String[] LABELS={"W","U","B","R","G","C","Gr","Bl"};
    private final EditBox hex;
    private final IntConsumer changed;
    private int rgb;
    private boolean syncing;
    public CounterColorControls(Consumer<AbstractWidget> add, Font font, int x,int y,int width,int initial,IntConsumer changed) {
        this.changed=changed;this.rgb=initial&0xFFFFFF;
        hex=new EditBox(font,x,y+20,width,18,Component.literal("Counter icon color (#RRGGBB)"));
        hex.setMaxLength(7);hex.setValue(String.format("#%06X",rgb));
        hex.setResponder(value -> {
            String v=value.startsWith("#")?value.substring(1):value;
            if(!syncing && v.matches("[0-9a-fA-F]{6}")) pick(Integer.parseInt(v,16));
        });
        for(int i=0;i<COLORS.length;i++) {
            final int color=COLORS[i];int left=x+i*width/8;int right=x+(i+1)*width/8;
            add.accept(new Swatch(left,y,Math.max(1,right-left-1),18,color,LABELS[i],()->rgb,this::select));
        }
        add.accept(hex);
        add.accept(new Spectrum(x,y+42,width,12,this::select));
    }
    public void setColor(int color){rgb=color&0xFFFFFF;syncing=true;hex.setValue(String.format("#%06X",rgb));syncing=false;}
    private void select(int color){setColor(color);pick(color);}
    private void pick(int color){rgb=color&0xFFFFFF;changed.accept(rgb);}
    private static final class Swatch extends LegacyWidget {
        private final int color;
        private final String label;
        private final java.util.function.IntSupplier selected;
        private final IntConsumer pick;
        Swatch(int x,int y,int w,int h,int color,String label,java.util.function.IntSupplier selected,IntConsumer pick){
            super(x,y,w,h,Component.literal("Counter color "+label));this.color=color;this.label=label;this.selected=selected;this.pick=pick;
        }
        @Override protected void renderWidget(GuiGraphics graphics,int mouseX,int mouseY,float delta){
            int border=selected.getAsInt()==color?0xFFFFFFFF:0xFF555555;
            graphics.fill(getX(),getY(),getX()+getWidth(),getY()+getHeight(),border);
            graphics.fill(getX()+1,getY()+1,getX()+getWidth()-1,getY()+getHeight()-1,0xFF000000|color);
            int brightness=((color>>16)&255)*299+((color>>8)&255)*587+(color&255)*114;
            var font=Minecraft.getInstance().font;
            graphics.drawString(font,label,getX()+(getWidth()-font.width(label))/2,getY()+5,brightness>140000?0xFF000000:0xFFFFFFFF,false);
        }
        @Override public boolean mouseClicked(MouseButtonEvent click,boolean doubled){
            if(!visible||!active||com.spider.mtgcard.client.compat.ClientCompat.legacyMouseButton(click)!=0||!isMouseOver(click.x(),click.y()))return false;
            pick.accept(color);return true;
        }
        @Override protected void updateWidgetNarration(NarrationElementOutput output){defaultButtonNarrationText(output);}
    }
    private static final class Spectrum extends LegacyWidget {
        private final IntConsumer pick;
        Spectrum(int x,int y,int width,int height,IntConsumer pick){super(x,y,width,height,Component.literal("Color spectrum"));this.pick=pick;}
        @Override protected void renderWidget(GuiGraphics graphics,int mouseX,int mouseY,float delta){
            ColorSpectrum.draw(graphics,getX(),getY(),getWidth(),getHeight());
        }
        @Override public boolean mouseClicked(MouseButtonEvent click,boolean doubled){
            if(!visible||!active||com.spider.mtgcard.client.compat.ClientCompat.legacyMouseButton(click)!=0||!isMouseOver(click.x(),click.y()))return false;
            pick.accept(ColorSpectrum.colorAt(click.x(),getX(),getWidth()));return true;
        }
        @Override protected void updateWidgetNarration(NarrationElementOutput output){defaultButtonNarrationText(output);}
    }
}
