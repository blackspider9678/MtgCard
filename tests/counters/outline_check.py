"""Render the actual slot-outline code against the vanilla texture without launching Minecraft."""
from pathlib import Path
from zipfile import ZipFile
import subprocess
import re
import tempfile

repo = Path(__file__).resolve().parents[2]
relative = Path("com/spider/mtgcard/client/ui/ItemSlotOutline.java")
sources = [repo / root / relative for root in ["src/client/java", "common/src/client/java",
                                              "fabric/src/client/java", "neoforge/src/main/java"]]
sources = [source for source in sources if source.exists()]
assert sources, "Cannot find ItemSlotOutline.java"
texture = None
for jar in (Path.home() / ".gradle/caches/fabric-loom/26.2").glob("*.jar"):
    with ZipFile(jar) as archive:
        name = "assets/minecraft/textures/item/echo_shard.png"
        if name in archive.namelist():
            texture = archive.read(name)
            break
assert texture, "Cannot locate the cached vanilla Echo Shard texture"

for actual in sources:
    text = actual.read_text(encoding="utf-8")
    modern = "import com.spider.mtgcard.client.compat.GuiGraphics;" in text
    graphics_package = "com.spider.mtgcard.client.compat" if modern else "net.minecraft.client.gui"
    resource_type = "ResourceLocation" if "ResourceLocation" in text else "Identifier"
    files = {
        "net/minecraft/resources/TYPE.java": """package net.minecraft.resources;
public record TYPE(String namespace,String path) {}
""",
        "com/mojang/blaze3d/platform/NativeImage.java": """package com.mojang.blaze3d.platform;
import java.io.*;import javax.imageio.ImageIO;import java.awt.image.BufferedImage;
public class NativeImage implements AutoCloseable {
 public static int reads;private final BufferedImage image;
 NativeImage(BufferedImage image){this.image=image;}
 public static NativeImage read(InputStream input)throws IOException{reads++;return new NativeImage(ImageIO.read(input));}
 public int getWidth(){return image.getWidth();}public int getHeight(){return image.getHeight();}
 public int getPixel(int x,int y){return image.getRGB(x,y);}
 public int getPixelRGBA(int x,int y){return image.getRGB(x,y);}
 public void close(){}
}
""",
        "net/minecraft/client/Minecraft.java": """package net.minecraft.client;
import java.io.*;import java.nio.file.*;import java.util.*;import net.minecraft.resources.TYPE;
public class Minecraft {
 private static final Minecraft INSTANCE=new Minecraft();
 public static Minecraft getInstance(){return INSTANCE;}
 public Manager getResourceManager(){return new Manager();}
 public static class Manager {public Optional<Resource> getResource(TYPE id){return Optional.of(new Resource());}}
 public static class Resource {public InputStream open()throws IOException{return Files.newInputStream(Path.of(System.getProperty("texture")));}}
}
""",
        "GRAPHICS/GuiGraphics.java": """package GRAPHICS_PACKAGE;
import java.awt.image.BufferedImage;
public class GuiGraphics {
 public final BufferedImage image=new BufferedImage(22,26,BufferedImage.TYPE_INT_ARGB);
 public void fill(int x0,int y0,int x1,int y1,int argb){
  for(int y=y0;y<y1;y++)for(int x=x0;x<x1;x++)image.setRGB(x,y,argb);
 }
}
""",
        "OutlineTest.java": """import GRAPHICS_PACKAGE.GuiGraphics;
import com.spider.mtgcard.client.ui.ItemSlotOutline;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.TYPE;
import java.awt.*;import java.awt.image.BufferedImage;import java.io.*;import javax.imageio.ImageIO;
public class OutlineTest {
 static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
 public static void main(String[] args)throws Exception{
  boolean[] square=new boolean[25];java.util.Arrays.fill(square,true);
  check(!ItemSlotOutline.boundary(square,5,5,2,2),"leave solid shape interior hollow");
  check(ItemSlotOutline.boundary(square,5,5,0,2),"keep outside edge");
  check(!ItemSlotOutline.boundary(new boolean[25],5,5,2,2),"do not fill transparent background");
  var source=ImageIO.read(new File(System.getProperty("texture")));
  var graphics=new GuiGraphics();var outline=new ItemSlotOutline();
  outline.draw(graphics,new TYPE("minecraft","textures/item/echo_shard.png"),3,5);
  outline.draw(graphics,new TYPE("minecraft","textures/item/echo_shard.png"),3,5);
  check(NativeImage.reads==1,"cache source mask for the screen lifetime");
  int drawn=0,opaque=0,interior=0;
  for(int y=0;y<16;y++)for(int x=0;x<16;x++){
   int pixel=graphics.image.getRGB(x+3,y+5);
   boolean solid=(source.getRGB(x,y)>>>24)>32;
   if(solid)opaque++;
   if(pixel!=0){drawn++;check(pixel==0xFF777777,"neutral gray only, no item colors");check(solid,"do not fill outside original silhouette");}
   if(solid && x>0 && y>0 && x<15 && y<15 && (source.getRGB(x-1,y)>>>24)>32 && (source.getRGB(x+1,y)>>>24)>32
      && (source.getRGB(x,y-1)>>>24)>32 && (source.getRGB(x,y+1)>>>24)>32){
    interior++;check(pixel==0,"no item artwork or filled center");
   }
  }
  check(drawn>0 && drawn<opaque && interior>0,"actual Echo Shard outline is hollow");
  var preview=new BufferedImage(216,216,BufferedImage.TYPE_INT_RGB);var g=preview.createGraphics();
  g.setColor(new Color(0x555555));g.fillRect(0,0,216,216);g.setColor(new Color(0x1A1A1A));g.fillRect(12,12,192,192);
  g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
  g.drawImage(graphics.image,12,12,204,204,3,5,19,21,null);g.dispose();
  ImageIO.write(preview,"png",new File(args[0]));
  System.out.println("PASS: gray boundary, transparent interior, transparent exterior, one source load; outline="+drawn+" pixels versus "+opaque+" filled pixels");
 }
}
""",
    }
    with tempfile.TemporaryDirectory(prefix="mtgcard-outline-check-") as directory:
        root = Path(directory)
        (root / "echo_shard.png").write_bytes(texture)
        paths = []
        for name, content in files.items():
            name = name.replace("TYPE", resource_type).replace("GRAPHICS", graphics_package.replace(".", "/"))
            content = re.sub(r"\bTYPE\b", resource_type, content).replace("GRAPHICS_PACKAGE", graphics_package)
            path = root / name
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(content, encoding="utf-8")
            paths.append(str(path))
        subprocess.run(["javac", "-encoding", "UTF-8", "-d", str(root / "classes"),
                        *paths, str(actual)], check=True)
        preview = repo / "build/previews/echo_shard_outline.png"
        preview.parent.mkdir(parents=True, exist_ok=True)
        print(actual.relative_to(repo), flush=True)
        subprocess.run(["java", "-Dtexture=" + str(root / "echo_shard.png"), "-cp", str(root / "classes"),
                        "OutlineTest", str(preview)], check=True)
