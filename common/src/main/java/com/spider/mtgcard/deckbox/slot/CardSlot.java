package com.spider.mtgcard.deckbox.slot;

import com.spider.mtgcard.util.CompatSlot;
import com.spider.mtgcard.item.ModItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.Slot;

public class CardSlot extends CompatSlot {
    public CardSlot(Container inv, int index, int x, int y) { super(inv, index, x, y); }
    @Override public boolean mayPlace(ItemStack stack) { return stack.is(ModItemTags.TCG_CARD); }
}
