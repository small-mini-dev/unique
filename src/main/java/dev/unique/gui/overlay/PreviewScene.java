package dev.unique.gui.overlay;
import net.minecraft.client.gui.DrawContext;
public final class PreviewScene {
 private PreviewScene() {}
 public static void render(DrawContext ctx,int x,int y,int w,int h) { ArtworkScene.render(ctx,x,y,w,h,false,true,true); }
 public static void moonlit(DrawContext ctx,int x,int y,int w,int h) { ArtworkScene.render(ctx,x,y,w,h,true,true,true); }
}
