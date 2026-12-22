package dev.unique.gui.component;

import dev.unique.gui.Palette;
import dev.unique.gui.overlay.OverlayLayout.Box;
import dev.unique.render.NvgCanvas;
import java.util.Map;
import java.util.List;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Equal square keycaps; every row is centered on the same axis. */
public final class KeyboardMap {
    private static final String[] ROWS={"QWERTYUIOP","ASDFGHJKL","ZXCVBNM"};
    private static final int GAP=3;
    private KeyboardMap() {}
    public static Box keyBox(Box area,int row,int column) {
        int size=Math.min(20,Math.max(1,(area.w()-GAP*9)/10));
        int rowWidth=ROWS[row].length()*size+(ROWS[row].length()-1)*GAP;
        return new Box(area.x()+(area.w()-rowWidth)/2+column*(size+GAP),area.y()+row*(size+GAP),size,size);
    }
    public static void draw(DrawContext ctx,TextRenderer font,Box area,Map<Integer,List<String>> bindings) {
        for(int row=0;row<ROWS.length;row++)for(int column=0;column<ROWS[row].length();column++) {
            int key=ROWS[row].charAt(column);Box box=keyBox(area,row,column);
            boolean bound=bindings.containsKey(key);
            NvgCanvas.panel(ctx,box.x(),box.y(),box.w(),box.h(),6,bound?(Palette.LAVA&0xFFFFFF)|0x38000000:Palette.GLASS);
            String letter=Character.toString((char)key);
            NvgCanvas.text(ctx,font,letter,box.x()+(box.w()-NvgCanvas.width(letter))/2,box.y()+(box.h()-9)/2,
                bound?Palette.TEXT:Palette.DIM,false);
        }
    }
}
