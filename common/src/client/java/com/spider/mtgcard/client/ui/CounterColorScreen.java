package com.spider.mtgcard.client.ui;
import com.spider.mtgcard.client.compat.LegacyScreen;
import com.spider.mtgcard.client.compat.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import java.util.function.IntConsumer;
/** Compact-screen fallback keeps the counter list and icon grid usable. */
public final class CounterColorScreen extends LegacyScreen {
    private final Screen parent;
    private final IntConsumer pick;
    private int rgb;
    public CounterColorScreen(Screen parent,int rgb,IntConsumer pick){super(Component.literal("Counter icon color"));this.parent=parent;this.rgb=rgb;this.pick=pick;}
    @Override protected void init(){
        int w=Math.min(220,width-24),x=(width-w)/2,y=(height-100)/2;
        new CounterColorControls(this::addRenderableWidget,font,x,y+16,w,rgb,color->{rgb=color;pick.accept(color);});
        addRenderableWidget(Button.builder(Component.literal("Done"),b->onClose()).bounds(x,y+78,w,20).build());
    }
    @Override public void render(GuiGraphics graphics,int mouseX,int mouseY,float delta){
        // Minecraft owns the frame blur. A second blur request crashes this popup.
        graphics.fill(0,0,width,height,0x99000000);
        int w=Math.min(220,width-24),x=(width-w)/2,y=(height-100)/2;
        graphics.fill(x-8,y-8,x+w+8,y+106,0xEE101010);
        graphics.drawString(font,title,x,y,0xFFFFFFFF);
        super.render(graphics,mouseX,mouseY,delta);
    }
    @Override public void onClose(){if(minecraft!=null)minecraft.gui.setScreen(parent);}
}
