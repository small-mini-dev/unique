package dev.unique.render;

import java.awt.Shape;
import java.awt.geom.PathIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Convex triangles avoid requiring a stencil attachment in Minecraft's GUI target. */
final class VectorMesh {
    private record Point(float x, float y) {}
    private static final Map<Shape, List<float[]>> CACHE = new WeakHashMap<>();
    private VectorMesh() {}

    static List<float[]> triangles(Shape shape) {
        return CACHE.computeIfAbsent(shape, VectorMesh::build);
    }

    private static List<float[]> build(Shape shape) {
        var result = new ArrayList<float[]>();
        var points = new ArrayList<Point>();
        var path = new java.awt.geom.Area(shape).getPathIterator(null, .15);
        float[] xy = new float[6];
        while (!path.isDone()) {
            int kind = path.currentSegment(xy);
            if (kind == PathIterator.SEG_MOVETO) {
                if (!points.isEmpty()) triangulate(points, result);
                points = new ArrayList<>();
                points.add(new Point(xy[0], xy[1]));
            } else if (kind == PathIterator.SEG_LINETO) points.add(new Point(xy[0], xy[1]));
            else if (kind == PathIterator.SEG_CLOSE) {
                triangulate(points, result);
                points = new ArrayList<>();
            }
            path.next();
        }
        if (!points.isEmpty()) triangulate(points, result);
        return List.copyOf(result);
    }

    private static void triangulate(ArrayList<Point> points, List<float[]> output) {
        if (points.size() > 1 && points.getFirst().equals(points.getLast())) points.removeLast();
        for (int i = points.size() - 1; i >= 0 && points.size() > 3; i--) {
            if (Math.abs(cross(points.get((i + points.size() - 1) % points.size()), points.get(i), points.get((i + 1) % points.size()))) < .0001f) points.remove(i);
        }
        float area = 0;
        for (int i = 0; i < points.size(); i++) {
            var a = points.get(i); var b = points.get((i + 1) % points.size());
            area += a.x * b.y - b.x * a.y;
        }
        if (area < 0) java.util.Collections.reverse(points);
        while (points.size() >= 3) {
            boolean found = false;
            for (int i = 0; i < points.size(); i++) {
                int before = (i + points.size() - 1) % points.size(), after = (i + 1) % points.size();
                var a = points.get(before); var b = points.get(i); var c = points.get(after);
                if (cross(a, b, c) <= .00001f) continue;
                boolean inside = false;
                for (int j = 0; j < points.size(); j++) {
                    if (j == before || j == i || j == after) continue;
                    var p = points.get(j);
                    if (cross(a, b, p) >= -.00001f && cross(b, c, p) >= -.00001f && cross(c, a, p) >= -.00001f) { inside = true; break; }
                }
                if (inside) continue;
                output.add(new float[]{a.x, a.y, b.x, b.y, c.x, c.y});
                points.remove(i); found = true; break;
            }
            if (!found) { if (Math.abs(signedArea(points)) < .01f) break; throw new IllegalArgumentException("Artwork contains a non-simple contour: " + points); }
        }
    }

        private static float signedArea(List<Point> points) {
        float value=0;
        for(int i=0;i<points.size();i++){var a=points.get(i);var b=points.get((i+1)%points.size());value+=a.x*b.y-b.x*a.y;}
        return value/2;
    }
    private static float cross(Point a, Point b, Point c) {
        return (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x);
    }
}

