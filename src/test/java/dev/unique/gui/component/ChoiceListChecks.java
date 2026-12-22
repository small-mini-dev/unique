package dev.unique.gui.component;

import dev.unique.gui.Theme;
import dev.unique.gui.Palette;
import dev.unique.gui.overlay.OverlayLayout.Box;
import dev.unique.setting.ModeSetting;
import org.lwjgl.glfw.GLFW;

public final class ChoiceListChecks {
    public static void main(String[] args) {
        var capture=new PointerCapture<Object>();var value=new Object();var box=new Box(10,20,40,25);
        capture.press(value,box,0);
        check(capture.release(15,25,1)==null&&capture.active(),"Wrong mouse button consumed capture");
        check(capture.release(80,25,0)==null&&!capture.active(),"Drag outside activated a module");
        capture.press(value,box,0);
        check(capture.release(15,25,0)==value,"Valid release lost module action");
        check(capture.release(15,25,0)==null,"Duplicate release repeated activation");
        capture.press(value,box,0);capture.cancel();
        check(!capture.active(),"Tab change retained module press");

        var setting=new ModeSetting("Placement","Screen","Screen","Entity");
        var list=new ChoiceList();var area=new Box(0,0,180,120);
        list.open(setting,new Box(30,95,120,25),area);
        check(list.bounds().bottom()<=area.bottom()&&list.bounds().y()>=0,"Bottom list escaped window");
        list.key(GLFW.GLFW_KEY_DOWN);list.key(GLFW.GLFW_KEY_ENTER);
        check(setting.is("Entity")&&!list.active(),"Keyboard choice failed");
        list.open(setting,box,area);list.key(GLFW.GLFW_KEY_UP);list.key(GLFW.GLFW_KEY_ESCAPE);
        check(setting.is("Entity")&&!list.active(),"Escape applied pending choice");
        list.open(setting,box,area);list.press(175,115,0);
        check(!list.active()&&setting.is("Entity"),"Outside press changed value");
        list.open(setting,box,area);Box menu=list.bounds();
        list.press(menu.x()+8,menu.y()+10,0);list.release(menu.x()+8,menu.y()+10,0);
        check(setting.is("Screen")&&!list.active(),"Pointer choice failed");
        var longSetting=new ModeSetting("Many","0","0","1","2","3","4","5","6","7");
        list.open(longSetting,box,new Box(0,0,240,240));list.scroll(-1);list.scroll(-1);
        for(int i=0;i<7;i++)list.key(GLFW.GLFW_KEY_DOWN);
        list.key(GLFW.GLFW_KEY_ENTER);check(longSetting.is("7"),"Scrolled keyboard choice failed");
        Theme.MINT.apply();check(Palette.LAVA==Theme.MINT.accent&&Palette.FOCUS==Palette.LAVA,"Theme did not update shared tokens");
        Theme.LILAC.apply();check((Palette.LAVA_SOFT&0xFFFFFF)==(Theme.LILAC.accent&0xFFFFFF),"Theme tint was stale");
        Theme.named("missing").apply();check(Palette.LAVA==Theme.ORIGINAL.accent,"Unknown theme lacked fallback");
        var opening=new MenuOpening();check(opening.offset(false,0)==6,"Menu reveal missing");
        check(opening.offset(false,220_000_000L)==0,"Menu reveal never settled");
        check(new MenuOpening().offset(true,0)==0,"Reduced motion retained menu reveal");
        System.out.println("Choice list, pointer capture, themes and menu reveal: interaction checks passed");
    }
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
}
