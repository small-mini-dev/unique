package dev.unique.render;
import java.awt.Shape;
import java.awt.geom.*;

public final class VectorMeshChecks {
    public static void main(String[] args) {
        var concave=new Path2D.Float();
        concave.moveTo(0,0);concave.lineTo(4,0);concave.lineTo(4,1);
        concave.lineTo(1,1);concave.lineTo(1,4);concave.lineTo(0,4);concave.closePath();
        check(concave,7,.001);
        var reverse=new Path2D.Float();
        reverse.moveTo(0,0);reverse.lineTo(0,4);reverse.lineTo(1,4);reverse.lineTo(1,1);
        reverse.lineTo(4,1);reverse.lineTo(4,0);reverse.closePath();
        check(reverse,7,.001);
        var rounded=new RoundRectangle2D.Float(0,0,10,10,4,4);
        check(rounded,100-(4-Math.PI)*4,.4);
        var cropped=new Area(rounded);cropped.intersect(new Area(new Rectangle2D.Float(0,7,10,3)));
        check(cropped,30-(4-Math.PI)*2,.4);
        var disjoint=new Area(new Rectangle2D.Float(0,0,2,2));
        disjoint.add(new Area(new Rectangle2D.Float(5,5,1,1)));
        check(disjoint,5,.001);
        System.out.println("Vector mesh: 5 area checks passed");
    }
    private static void check(Shape shape,double expected,double tolerance) {
        double area=0;
        for(var t:VectorMesh.triangles(shape))area+=Math.abs((t[2]-t[0])*(t[5]-t[1])-(t[3]-t[1])*(t[4]-t[0]))/2;
        if(Math.abs(area-expected)>tolerance)throw new AssertionError("Expected area "+expected+", got "+area);
    }
}
