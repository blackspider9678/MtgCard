package com.spider.mtgcard.util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtAccounter;
import java.nio.file.Files;
public final class CounterColorsTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        var meta=new CompoundTag();
        meta.putString("unrelated","keep me");
        check(CounterColorData.read(meta,"poison")==0xFF0000,"legacy counters default red");
        CounterColorData.writeMeta(meta,"poison",0x00FF00);
        CounterColorData.writeMeta(meta,"energy",0x0000FF);
        check(CounterColorData.read(meta,"poison")==0x00FF00,"poison color saved");
        check(CounterColorData.read(meta,"energy")==0x0000FF,"independent energy color");
        CounterColorData.writeMeta(meta,"poison",0xAB123456);
        check(CounterColorData.read(meta,"poison")==0x123456,"colors masked to RGB");
        check(CounterColorData.read(meta,"energy")==0x0000FF,"editing one preserves another");
        check(CounterColorData.read(meta,"missing")==0xFF0000,"unset counter keeps default");
        var file=Files.createTempFile("mtgcard-counter-colors-",".nbt");
        try {
            NbtIo.writeCompressed(meta,file);
            var restored=NbtIo.readCompressed(file,NbtAccounter.unlimitedHeap());
            check(meta.equals(restored),"NBT roundtrip preserves color data and unrelated metadata");
            check(CounterColorData.read(restored,"poison")==0x123456,"color survives save/reload");
        }finally{Files.deleteIfExists(file);}
        check(CounterColorMath.recolor(0x80FF0000,0x00FF00)==0x8000FF00,"red becomes chosen color, alpha preserved");
        check(CounterColorMath.recolor(0xFFC00000,0x00FF00)==0xFF00C000,"shading preserved");
        check(CounterColorMath.recolor(0xFFFFFFFF,0x00FF00)==0xFFFFFFFF,"white details preserved");
        check(CounterColorMath.recolor(0xFF000000,0x00FF00)==0xFF000000,"black details preserved");
        check(CounterColorMath.recolor(0x00FF0000,0x00FF00)==0x00FF0000,"transparent pixels preserved");
        System.out.println("PASS: independent colors, RGB masking, legacy defaults, NBT save/reload, alpha, shading, non-red details");
    }
}
