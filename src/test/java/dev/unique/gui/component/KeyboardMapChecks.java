package dev.unique.gui.component;

import dev.unique.gui.overlay.OverlayLayout.Box;

public final class KeyboardMapChecks {
    public static void main(String[] args) {
        int checks=0;
        for(int width:new int[]{150,198,223,300}) {
            var area=new Box(17,31,width,72);int[] counts={10,9,7};
            for(int row=0;row<3;row++) {
                Box first=KeyboardMap.keyBox(area,row,0),last=KeyboardMap.keyBox(area,row,counts[row]-1);
                check(Math.abs(first.x()+last.right()-2*area.x()-area.w())<=1,"Keyboard row is off center");checks++;
                check(first.x()>=area.x()&&last.right()<=area.right()&&last.bottom()<=area.bottom(),"Keyboard escaped its region");checks++;
                for(int column=0;column<counts[row];column++) {
                    Box key=KeyboardMap.keyBox(area,row,column);
                    check(key.w()==first.w()&&key.h()==first.h(),"Unequal keycap size");checks++;
                    if(column>0){check(key.x()-KeyboardMap.keyBox(area,row,column-1).right()==3,"Unequal keycap gap");checks++;}
                }
            }
        }
        System.out.println("Keyboard geometry: "+checks+" equal-size, centered-row and spacing checks passed");
    }
    private static void check(boolean value,String reason){if(!value)throw new AssertionError(reason);}
}
