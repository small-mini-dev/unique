package dev.unique.gui.hud;

import dev.unique.config.Checkpoints;
import dev.unique.gui.Palette;
import dev.unique.module.impl.hud.HudWidgets;
import dev.unique.render.NvgCanvas;
import java.awt.geom.Path2D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** North-up surface map styled with the same glass, type and accents as the client. */
public final class RadarWidget {
    private static final int GLASS=0x60211C2C, QUIET=0xA6F4F1F6;
    private static final float LABEL_SCALE=.72f;
    private static final Path2D.Float POINTER=pointer();

    private RadarWidget() {}

    public static void draw(DrawContext ctx,MinecraftClient client,SurfaceMap map,int x,int y,int size,Checkpoints.Point point) {
        int cx=x+size/2,cy=y+size/2;
        NvgCanvas.glass(ctx,x,y,size,size,10,HudWidgets.blurRadius(),HudWidgets.glassTint());
        map.draw(ctx,client.world,client.player,cx,cy);

        label(ctx,client,"N",cx,y+4,Palette.LAVA);
        label(ctx,client,"S",cx,y+size-10,QUIET);
        label(ctx,client,"W",x+5,cy-3,QUIET);
        label(ctx,client,"E",x+size-5,cy-3,QUIET);

        if(point!=null) {
            var offset=HudGeometry.limit(point.x()+.5-client.player.getX(),point.z()+.5-client.player.getZ(),21);
            int px=cx+(int)Math.round(offset.x()),py=cy+(int)Math.round(offset.z());
            NvgCanvas.panel(ctx,px-3,py-3,6,6,3,0x245FE0D8);
            NvgCanvas.panel(ctx,px-1,py-1,3,3,2,Palette.SOUL);
        }

        NvgCanvas.panel(ctx,cx-5,cy-5,10,10,5,(Palette.LAVA&0xFFFFFF)|0x20000000);
        var matrices=ctx.getMatrices();
        matrices.pushMatrix();
        try {
            matrices.translate(cx,cy).rotate((float)Math.toRadians(client.player.getYaw()+180));
            NvgCanvas.shape(ctx,POINTER,Palette.LAVA);
        } finally {
            matrices.popMatrix();
        }
    }

    private static void label(DrawContext ctx,MinecraftClient client,String value,int centerX,int top,int color) {
        var matrices=ctx.getMatrices();
        matrices.pushMatrix();
        try {
            matrices.translate(centerX,top).scale(LABEL_SCALE);
            NvgCanvas.centeredText(ctx,client.textRenderer,value,0,0,color);
        } finally {
            matrices.popMatrix();
        }
    }

    private static Path2D.Float pointer() {
        var shape=new Path2D.Float();
        shape.moveTo(0,-4);shape.lineTo(3,3);shape.lineTo(0,1.5);shape.lineTo(-3,3);shape.closePath();
        return shape;
    }
}
