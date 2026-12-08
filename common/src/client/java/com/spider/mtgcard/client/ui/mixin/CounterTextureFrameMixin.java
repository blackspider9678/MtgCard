package com.spider.mtgcard.client.ui.mixin;

import com.spider.mtgcard.client.ui.CounterIconColors;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** GuiRenderer has consumed this frame's extracted texture views before retirement begins. */
@Mixin(GameRenderer.class)
public abstract class CounterTextureFrameMixin {
    @Inject(method="render",at=@At("TAIL"))
    private void mtgcard$finishCounterTextureFrame(CallbackInfo ci) {
        CounterIconColors.finishFrame();
    }
}
