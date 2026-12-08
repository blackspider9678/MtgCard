package com.spider.mtgcard.mixin;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(DirectionalPlaceContext.class)
public interface DirectionalPlaceContextAccessor {
    @Accessor("direction")
    Direction mtgcard$getDirection();
}
