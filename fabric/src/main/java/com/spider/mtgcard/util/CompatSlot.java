package com.spider.mtgcard.util;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;

/** Bridges the inventory slot constructor for this loader's Minecraft version. */
public class CompatSlot extends Slot {
    public CompatSlot(Container container, int index, int x, int y) {
        super(container, index, x, y, container instanceof net.minecraft.world.entity.player.Inventory
                ? (index < 9 ? Section.HOTBAR : Section.INVENTORY) : Section.CONTAINER);
    }
}
