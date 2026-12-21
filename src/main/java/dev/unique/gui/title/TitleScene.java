package dev.unique.gui.title;
import dev.unique.gui.overlay.ArtworkScene;
import dev.unique.render.NvgCanvas;
import net.minecraft.client.gui.DrawContext;
public final class TitleScene {
 private TitleScene() {}
 public static void render(DrawContext ctx,int width,int height) {
  ArtworkScene.render(ctx,0,0,width,height,true,false,false);
  int middle=(int)(width*.42f),end=(int)(width*.72f);
  NvgCanvas.horizontalGradient(ctx,0,0,middle,height,0xD6080912,0x52080912);
  NvgCanvas.horizontalGradient(ctx,middle,0,end,height,0x52080912,0x00080912);
 }
}
