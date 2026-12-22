package dev.unique.gui.hud;

public final class TargetPlacementChecks {
    public static void main(String[] args) {
        var screen = TargetPlacement.screen(640, 360);
        check(screen.x() + TargetPlacement.WIDTH <= 628 && screen.y() + TargetPlacement.HEIGHT <= 348, "Screen card escaped viewport");
        var atCenter = TargetPlacement.entity(0, 0, .9, .234375, 640, 360);
        check(atCenter != null && Math.abs(atCenter.scale()-1)<.00001 && atCenter.x()==245 && atCenter.y()==159, "Wrong world projection");
        var moved = TargetPlacement.entity(.3, -.2, .9, .534375, 640, 360);
        check(moved != null && moved.x()>atCenter.x() && moved.y()>atCenter.y(), "Card did not follow entity motion");
        var distant = TargetPlacement.entity(0, 0, .95, .1171875, 640, 360);
        check(distant != null && Math.abs(distant.scale()-.5)<.00001, "World card did not shrink with distance");
        var resized = TargetPlacement.entity(0, 0, .9, .234375, 1280, 720);
        check(resized.x()==atCenter.x()*2 && resized.y()==atCenter.y()*2 && resized.scale()==2, "Viewport resize lost anchor");
        check(TargetPlacement.entity(3,0,.9,3.2,640,360)==null, "Offscreen card stuck to edge");
        check(TargetPlacement.entity(0,0,1.1,.2,640,360)==null, "Behind-camera projection retained card");
        check(TargetPlacement.entity(Double.NaN,0,.9,.2,640,360)==null, "Invalid coordinate retained card");
        check(TargetPlacement.entity(0,0,.9,Double.POSITIVE_INFINITY,640,360)==null, "Invalid size retained card");
        check(TargetPlacement.entity(0,0,.9,.00001,640,360)==null, "Subpixel card retained");
        System.out.println("Target placement: 10 projection, viewport, following and distance checks passed");
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
