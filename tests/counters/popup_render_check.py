"""Compile the actual popup against a render harness that rejects duplicate blur.

Run with: python tests/counters/popup_render_check.py
No game window or graphics context is required.
"""
from pathlib import Path
import subprocess
import tempfile

repo = Path(__file__).resolve().parents[2]
package = Path("com/spider/mtgcard/client")
candidates = [
    repo / "src/client/java" / package / "ui/CounterColorScreen.java",
    repo / "common/src/client/java" / package / "ui/CounterColorScreen.java",
    repo / "fabric/src/client/java" / package / "ui/CounterColorScreen.java",
    repo / "neoforge/src/main/java" / package / "ui/CounterColorScreen.java",
]
sources = [path for path in candidates if path.exists()]
assert sources, "Cannot find CounterColorScreen.java"

for actual in sources:
    modern = "import com.spider.mtgcard.client.compat.GuiGraphics;" in actual.read_text(encoding="utf-8")
    graphics_import = ("com.spider.mtgcard.client.compat.GuiGraphics" if modern
                       else "net.minecraft.client.gui.GuiGraphics")
    stubs = {
        "net/minecraft/network/chat/Component.java": """
package net.minecraft.network.chat;
public record Component(String text) { public static Component literal(String text){return new Component(text);} }
""",
        "net/minecraft/client/gui/screens/Screen.java": """
package net.minecraft.client.gui.screens;
public class Screen { public int width=480,height=255; public void onClose(){} }
""",
        "net/minecraft/client/gui/GuiGraphics.java": """
package net.minecraft.client.gui;
import java.util.*;
public class GuiGraphics {
 public final List<int[]> fills=new ArrayList<>();
 public void fill(int x0,int y0,int x1,int y1,int color){fills.add(new int[]{x0,y0,x1,y1,color});}
 public void drawString(Object font,Object text,int x,int y,int color){}
}
""",
        "com/spider/mtgcard/client/compat/GuiGraphics.java": """
package com.spider.mtgcard.client.compat;
public class GuiGraphics extends net.minecraft.client.gui.GuiGraphics {}
""",
        "com/spider/mtgcard/client/compat/LegacyScreen.java": """
package com.spider.mtgcard.client.compat;
import GRAPHICS;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
public class LegacyScreen extends Screen {
 public static int renderCalls;
 protected final Object font=new Object();
 protected final Component title;
 protected final Game minecraft=new Game();
 public LegacyScreen(Component title){this.title=title;}
 protected void init(){}
 protected <T> T addRenderableWidget(T widget){return widget;}
 protected void renderBackground(GuiGraphics graphics,int mx,int my,float delta){
  throw new IllegalStateException("Can only blur once per frame");
 }
 public void render(GuiGraphics graphics,int mx,int my,float delta){renderCalls++;}
 public static class Game {
  public static Screen shown;
  public final Game gui=this;
  public void setScreen(Screen screen){shown=screen;}
 }
}
""".replace("GRAPHICS", graphics_import),
        "net/minecraft/client/gui/components/Button.java": """
package net.minecraft.client.gui.components;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
public class Button {
 public static Builder builder(Component label,Consumer<Button> click){return new Builder();}
 public static class Builder {
  public Builder bounds(int x,int y,int width,int height){return this;}
  public Button build(){return new Button();}
 }
}
""",
        "com/spider/mtgcard/client/ui/CounterColorControls.java": """
package com.spider.mtgcard.client.ui;
import java.util.function.*;
public class CounterColorControls {
 public static IntConsumer onPick;
 public CounterColorControls(Consumer<Object> add,Object font,int x,int y,int width,int rgb,IntConsumer pick){onPick=pick;}
}
""",
        "com/spider/mtgcard/client/ui/CounterColorScreenTest.java": """
package com.spider.mtgcard.client.ui;
import GRAPHICS;
import net.minecraft.client.gui.screens.Screen;
import com.spider.mtgcard.client.compat.LegacyScreen;
public class CounterColorScreenTest {
 private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
 public static void main(String[] args){
  Screen parent=new Screen();int[] selected={0};
  var popup=new CounterColorScreen(parent,0xFF0000,rgb->selected[0]=rgb);
  for(int[] size:new int[][]{{480,255},{320,240},{854,480}}){
   popup.width=size[0];popup.height=size[1];popup.init();
   for(int frame=0;frame<100;frame++){
    var graphics=new GuiGraphics();popup.render(graphics,40,40,0);
    var dim=graphics.fills.getFirst();
    check(dim[0]==0 && dim[1]==0 && dim[2]==size[0] && dim[3]==size[1],"dim full viewport");
    var panel=graphics.fills.get(1);
    check(panel[0]>=0 && panel[1]>=0 && panel[2]<=size[0] && panel[3]<=size[1],"popup stays inside viewport");
   }
  }
  check(LegacyScreen.renderCalls==300,"render controls exactly once per frame");
  CounterColorControls.onPick.accept(0x123456);
  check(selected[0]==0x123456,"forward selected color");
  popup.onClose();check(LegacyScreen.Game.shown==parent,"return to card editor");
  System.out.println("PASS: no duplicate blur; 300 render frames; compact layouts; color callback; return to editor");
 }
}
""".replace("GRAPHICS", graphics_import),
    }
    with tempfile.TemporaryDirectory(prefix="mtgcard-popup-check-") as directory:
        root = Path(directory)
        files = []
        for relative, content in stubs.items():
            path = root / relative
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(content, encoding="utf-8")
            files.append(str(path))
        subprocess.run(["javac", "-encoding", "UTF-8", "-d", str(root / "classes"),
                        *files, str(actual)], check=True)
        print(actual.relative_to(repo), flush=True)
        subprocess.run(["java", "-cp", str(root / "classes"),
                        "com.spider.mtgcard.client.ui.CounterColorScreenTest"], check=True)
