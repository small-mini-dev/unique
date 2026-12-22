package dev.unique.gui.component;

import dev.unique.gui.Palette;
import dev.unique.gui.Theme;
import dev.unique.gui.overlay.OverlayLayout.Box;
import dev.unique.module.impl.misc.InterfaceOptions;
import dev.unique.render.NvgCanvas;
import dev.unique.setting.ModeSetting;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

/** Reusable glass option list for module modes, themes, or any ModeSetting. */
public final class ChoiceList {
    private static final int ROW=21, INSET=4;
    private final PointerCapture<Integer> pointer = new PointerCapture<>();
    private ModeSetting setting;
    private Box bounds;
    private int focus, first;
    private long openedAt;

    public boolean active() { return setting != null; }
    public boolean isOpenFor(ModeSetting target) { return setting == target; }
    public Box bounds() { return bounds; }
    public void close() { setting=null; pointer.cancel(); }
    public void open(ModeSetting setting, Box anchor, Box area) {
        this.setting=setting;
        openedAt = System.nanoTime();
        focus=Math.max(0,setting.modes().indexOf(setting.get()));
        int rows=Math.min(6,setting.modes().size()), height=rows*ROW+INSET*2;
        boolean isTheme = "Theme".equals(setting.name());
        int textPad = isTheme ? 40 : 30;
        int longest = 0;
        for (String mode : setting.modes()) longest = Math.max(longest, NvgCanvas.width(mode));
        int width=Math.min(area.w(), Math.max(64, longest + textPad));
        int y=anchor.bottom()+3;
        if(y+height>area.bottom())y=anchor.y()-height-3;
        bounds=new Box(Math.clamp(anchor.right()-width,area.x(),Math.max(area.x(),area.right()-width)),
            Math.clamp(y,area.y(),Math.max(area.y(),area.bottom()-height)),width,Math.min(height,area.h()));
        first=Math.clamp(focus-rows+1,0,Math.max(0,setting.modes().size()-rows));
        pointer.cancel();
    }
    public static void anchor(DrawContext ctx, TextRenderer font, Box box, String label, String value, boolean hover) {
        anchor(ctx,font,box,label,value,hover,0,false);
    }
    public static void anchor(DrawContext ctx,TextRenderer font,Box box,String label,String value,boolean hover,int indicatorColor) {
        anchor(ctx,font,box,label,value,hover,indicatorColor,false);
    }
    public static void anchor(DrawContext ctx,TextRenderer font,Box box,String label,String value,boolean hover,int indicatorColor,boolean open) {
        if(hover||open)NvgCanvas.glass(ctx,box.x(),box.y(),box.w(),box.h(),8,12.5f,0x681A1622,.45f);
        int rightPad = indicatorColor != 0 ? 28 : 18;
        int valueWidth=Math.min(Math.max(0, box.w() - NvgCanvas.width(label) - rightPad - 10), NvgCanvas.width(value));
        if (valueWidth < NvgCanvas.width(value)) valueWidth = Math.min(box.w() / 2, NvgCanvas.width(value));
        NvgCanvas.text(ctx,font,fitOption(label,Math.max(0,box.w()-valueWidth-rightPad-4)),box.x()+6,box.y()+(box.h()-9)/2,hover||open?Palette.TEXT:Palette.DIM,false);
        NvgCanvas.text(ctx,font,fitOption(value,Math.max(0,valueWidth)),box.right()-valueWidth-16,box.y()+(box.h()-9)/2,Palette.TEXT,false);
        if(indicatorColor!=0)Controls.colorSwatch(ctx,box.right()-valueWidth-25,box.y()+box.h()/2,7,indicatorColor);
        float yTop = open ? 13f : 7f, yMid = open ? 7f : 13f;
        NvgCanvas.stroke(ctx,box.right()-12,box.y()+(box.h()-8)/2,8,1.8f,hover||open?Palette.TEXT:Palette.DIM,new float[][]{{4,yTop,10,yMid,16,yTop}});
    }
    private static String fitOption(String text, int maxWidth) {
        if (text.length() <= 10 || NvgCanvas.width(text) <= maxWidth) return text;
        String trimmed = NvgCanvas.trim(text, Math.max(0, maxWidth - NvgCanvas.width("…")));
        return trimmed.isEmpty() ? "" : trimmed + "…";
    }
    public void draw(DrawContext ctx,TextRenderer font,int mx,int my) {
        if(!active())return;
        if(!setting.isVisible()){close();return;}
        float progress = InterfaceOptions.reducedMotion() ? 1f : Math.clamp((System.nanoTime() - openedAt) / 150_000_000f, 0f, 1f);
        float eased = 1f - (1f - progress) * (1f - progress) * (1f - progress);
        float scale = 0.94f + 0.06f * eased;
        var matrices = ctx.getMatrices();
        matrices.pushMatrix();
        try {
            float cx = bounds.x() + bounds.w() / 2f, cy = bounds.y() + bounds.h() / 2f;
            matrices.translate(cx, cy + (1f - eased) * 3f).scale(scale).translate(-cx, -cy);
            NvgCanvas.glass(ctx,bounds.x(),bounds.y(),bounds.w(),bounds.h(),12,12.5f,0x78211C2C,.5f);
            ctx.enableScissor(bounds.x(),bounds.y(),bounds.right(),bounds.bottom());
            try {
                boolean isTheme = "Theme".equals(setting.name());
                for(int i=first;i<setting.modes().size()&&i<first+rows();i++) {
                    String option = setting.modes().get(i);
                    Box row=row(i); boolean hot=row.contains(mx,my), selected=setting.is(option);
                    int accent = isTheme ? ("Custom".equals(option) ? Palette.LAVA : Theme.named(option).accent) : Palette.LAVA;
                    if(hot||i==focus)NvgCanvas.panel(ctx,row.x(),row.y(),row.w(),row.h(),8,isTheme&&(selected||hot)?((accent&0xFFFFFF)|0x22000000):Palette.GLASS);
                    int textX = row.x() + (isTheme ? 20 : 8);
                    if(isTheme)Controls.colorSwatch(ctx,row.x()+11,row.y()+ROW/2,7,accent);
                    NvgCanvas.text(ctx,font,fitOption(option,row.right()-textX-14),textX,row.y()+(ROW-9)/2,
                        Palette.TEXT,false);
                    if(selected)NvgCanvas.panel(ctx,row.right()-9,row.y()+(ROW-3)/2,3,3,2,accent);
                }
            } finally {ctx.disableScissor();}
        } finally {
            matrices.popMatrix();
        }
    }
    private int rows(){return Math.max(1,(bounds.h()-INSET*2)/ROW);}
    private Box row(int index){return new Box(bounds.x()+INSET,bounds.y()+INSET+(index-first)*ROW,bounds.w()-INSET*2,ROW);}
    public boolean press(double x,double y,int button) {
        if(!active())return false;
        if(!bounds.contains(x,y)){close();return true;}
        for(int i=first;i<setting.modes().size()&&i<first+rows();i++)if(row(i).contains(x,y)) {
            focus=i; pointer.press(i,row(i),button); break;
        }
        return true;
    }
    public boolean release(double x,double y,int button) {
        if(!active())return false;
        Integer choice=pointer.release(x,y,button);
        if(choice!=null){setting.set(setting.modes().get(choice));close();}
        return true;
    }
    public boolean scroll(double amount) {
        if(!active())return false;
        first=Math.clamp(first+(amount<0?1:-1),0,Math.max(0,setting.modes().size()-rows()));
        return true;
    }
    public boolean key(int key) {
        if(!active())return false;
        if(key==GLFW.GLFW_KEY_ESCAPE||key==GLFW.GLFW_KEY_TAB){close();return true;}
        if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER||key==GLFW.GLFW_KEY_SPACE){setting.set(setting.modes().get(focus));close();return true;}
        if(key==GLFW.GLFW_KEY_UP||key==GLFW.GLFW_KEY_DOWN){
            focus=Math.floorMod(focus+(key==GLFW.GLFW_KEY_DOWN?1:-1),setting.modes().size());
            if(focus<first)first=focus;else if(focus>=first+rows())first=focus-rows()+1;
        }
        return true;
    }
}
