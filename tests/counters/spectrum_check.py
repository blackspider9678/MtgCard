"""Verify the actual shared spectrum's colors and mouse-to-color mapping, without a game window."""
from pathlib import Path
import subprocess
import tempfile

repo = Path(__file__).resolve().parents[2]
relative = Path("com/spider/mtgcard/client/ui/ColorSpectrum.java")
sources = [repo / root / relative for root in ["src/client/java", "common/src/client/java",
                                              "fabric/src/client/java", "neoforge/src/main/java"]]
sources = [source for source in sources if source.exists()]
assert sources, "Cannot find ColorSpectrum.java"

for actual in sources:
    modern = "import com.spider.mtgcard.client.compat.GuiGraphics;" in actual.read_text(encoding="utf-8")
    package = "com.spider.mtgcard.client.compat" if modern else "net.minecraft.client.gui"
    with tempfile.TemporaryDirectory(prefix="mtgcard-spectrum-check-") as directory:
        root = Path(directory)
        graphics = root / Path(package.replace(".", "/")) / "GuiGraphics.java"
        graphics.parent.mkdir(parents=True)
        graphics.write_text("""package PACKAGE;
import java.util.*;
public class GuiGraphics {
 public final List<int[]> fills=new ArrayList<>();
 public void fill(int x0,int y0,int x1,int y1,int argb){fills.add(new int[]{x0,y0,x1,y1,argb});}
}
""".replace("PACKAGE", package), encoding="utf-8")
        test = root / "SpectrumTest.java"
        test.write_text("""import PACKAGE.GuiGraphics;
import com.spider.mtgcard.client.ui.ColorSpectrum;
public class SpectrumTest {
 static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
 public static void main(String[] args){
  int x=37,width=601;
  int[] expected={0xFF0000,0xFFFF00,0x00FF00,0x00FFFF,0x0000FF,0xFF00FF,0xFF0000};
  for(int i=0;i<expected.length;i++)check(ColorSpectrum.colorAt(x+i*100,x,width)==expected[i],"spectrum anchor "+i);
  check(ColorSpectrum.colorAt(x-500,x,width)==0xFF0000,"clamp dragging past left edge");
  check(ColorSpectrum.colorAt(x+width+500,x,width)==0xFF0000,"clamp dragging past right edge");
  check(ColorSpectrum.colorAt(x,x,1)==0xFF0000,"one-pixel bar is valid");
  var graphics=new GuiGraphics();ColorSpectrum.draw(graphics,x,12,width,14);
  check(graphics.fills.size()==width,"cover every column");
  for(int i=0;i<width;i++){
   int[] sample=graphics.fills.get(i);
   check(sample[0]==x+i && sample[2]==x+i+1 && sample[1]==12 && sample[3]==26,"draw inside supplied rectangle");
   check(sample[4]==(0xFF000000|ColorSpectrum.colorAt(x+i,x,width)),"select the displayed color");
  }
  System.out.println("PASS: seven hue anchors; offset coordinates; drag clamping; narrow bars; rendered-color selection");
 }
}
""".replace("PACKAGE", package), encoding="utf-8")
        subprocess.run(["javac", "-encoding", "UTF-8", "-d", str(root / "classes"),
                        str(graphics), str(actual), str(test)], check=True)
        print(actual.relative_to(repo), flush=True)
        subprocess.run(["java", "-cp", str(root / "classes"), "SpectrumTest"], check=True)
