package com.spider.mtgcard.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Per-counter icon colors; missing values retain the original appearance. */
public final class CounterColorData {
    private CounterColorData() {}
    public static int read(CompoundTag meta, String key) {
        return meta.getCompound("counter_colors").orElseGet(CompoundTag::new).getInt(key).orElse(0xFF0000) & 0xFFFFFF;
    }
    public static void write(ItemStack stack, String key, int rgb) {
        if (stack.isEmpty() || key == null || key.isBlank()) return;
        var data = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag root = data == null ? new CompoundTag() : data.copyTag();
        CompoundTag meta = root.getCompound("mtg_meta").orElseGet(CompoundTag::new);
        writeMeta(meta,key,rgb);
        root.put("mtg_meta", meta);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    public static void writeMeta(CompoundTag meta,String key,int rgb){
        if(key==null || key.isBlank())return;
        CompoundTag colors = meta.getCompound("counter_colors").orElseGet(CompoundTag::new);
        colors.putInt(key, rgb & 0xFFFFFF);
        meta.put("counter_colors", colors);
    }

}
