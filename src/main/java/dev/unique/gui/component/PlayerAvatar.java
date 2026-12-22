package dev.unique.gui.component;

import dev.unique.render.NvgCanvas;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.SkinTextures;

/** Real pixel skin, including its hat layer, inside one reusable rounded portrait. */
public final class PlayerAvatar {
    private PlayerAvatar() {}
    public static void draw(DrawContext ctx,SkinTextures skin,int x,int y,int size,int radius) {
        var texture=skin.body().texturePath();
        NvgCanvas.roundedTexture(ctx,texture,x,y,size,size,radius,8,8,8,8);
        NvgCanvas.roundedTexture(ctx,texture,x,y,size,size,radius,40,8,8,8);
    }
}
