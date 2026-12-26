package dev.beijong.mcblack;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import static dev.beijong.mcblack.FogMesh.*;

/** Minimal CPU renderer. Use ordinary depth for solid scenery, then sort the game's translucent quads. */
final class Raster {
    record P(double x, double y, double z) {
        P add(P p) { return new P(x+p.x, y+p.y, z+p.z); }
        P sub(P p) { return new P(x-p.x, y-p.y, z-p.z); }
        P times(double t) { return new P(x*t,y*t,z*t); }
        double dot(P p) { return x*p.x + y*p.y + z*p.z; }
        P cross(P p) { return new P(y*p.z-z*p.y,z*p.x-x*p.z,x*p.y-y*p.x); }
        P unit() { return times(1/Math.sqrt(dot(this))); }
        P mix(P p, double t) { return times(1-t).add(p.times(t)); }
        Vertex vertex(int rgb) { return new Vertex(x,y,z,0xff000000 | rgb); }
    }

    private record Screen(double x, double y, double depth, int color) {}
    private record Layer(double distance, Quad q) {}

    private final P eye, forward, right, up;
    private final int width, height;
    private final double focal;
    private final int[] rgb;
    private final float[] depth;
    final BufferedImage image;

    Raster(int w, int h, P eye, P target, double focal) {
        this.eye = eye;
        this.forward = target.sub(eye).unit();
        this.right = new P(-forward.z, 0, forward.x).unit();
        this.up = right.cross(forward);
        this.width = w;
        this.height = h;
        this.focal = focal;
        image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        rgb = ((DataBufferInt)image.getRaster().getDataBuffer()).getData();
        depth = new float[w*h];
        for (int y=0; y<h; y++) {
            double sky = Math.clamp((y - h*.5)/focal + forward.y + .6, 0, 1);
            Arrays.fill(rgb, w*y, w*(y+1), blend(0x182a46, 0xe38c5c, sky*sky));
        }
    }

    private static int blend(int a, int b, double v) {
        int k = (int)(v * 256);
        int rb = (a & 0xff00ff) * (256-k) + (b & 0xff00ff)*k;
        int g = (a & 0xff00) * (256-k) + (b & 0xff00)*k;
        return ((rb >>> 8) & 0xff00ff) | ((g >>> 8) & 0xff00);
    }

    static int shade(int rgb, double factor) {
        return blend(0, rgb, factor);
    }

    private double z(Vertex v) {
        return (v.x()-eye.x)*forward.x + (v.y()-eye.y)*forward.y + (v.z()-eye.z)*forward.z;
    }

    void solids(List<Quad> faces) {
        for (Quad face : faces) draw(face, false);
    }

    void translucent(List<Quad> faces) {
        var sorted = new ArrayList<Layer>(faces.size());
        for (var q : faces) {
            double distance = z(q.a()) + z(q.b()) + z(q.c()) + z(q.d());
            if (distance > -12) sorted.add(new Layer(distance, q));
        }
        sorted.sort(Comparator.comparingDouble(Layer::distance).reversed());
        for (var layer : sorted) draw(layer.q(), true);
    }

    private void draw(Quad q, boolean fog) {
        var a = project(q.a());
        var b = project(q.b());
        var c = project(q.c());
        var d = project(q.d());
        if (a == null || b == null || c == null || d == null) {
            if (a != null || b != null || c != null || d != null) clipped(q, fog);
            return;
        }
        triangle(a,b,c,fog);
        triangle(a,c,d,fog);
    }

    private static final double NEAR = .12;

    private void clipped(Quad q, boolean fog) {
        var polygon = new ArrayList<Screen>();
        var previous = q.d();
        for (var vertex : List.of(q.a(),q.b(),q.c(),q.d())) {
            double a = z(previous), b = z(vertex);
            if ((a < NEAR) != (b < NEAR)) {
                double t = (NEAR-a)/(b-a);
                var v = new Vertex(previous.x() + (vertex.x()-previous.x())*t,
                        previous.y() + (vertex.y()-previous.y())*t,
                        previous.z() + (vertex.z()-previous.z())*t, vertex.argb());
                polygon.add(screen(v, NEAR));
            }
            if (b >= NEAR) polygon.add(screen(vertex,b));
            previous = vertex;
        }
        for (int i=2; i<polygon.size(); i++) triangle(polygon.get(0),polygon.get(i-1),polygon.get(i),fog);
    }

    private Screen project(Vertex v) {
        double d = z(v);
        return d < NEAR ? null : screen(v,d);
    }

    private Screen screen(Vertex v, double d) {
        double x = v.x()-eye.x, y = v.y()-eye.y, z = v.z()-eye.z;
        return new Screen(width*.5 + (x*right.x + z*right.z)*focal/d,
                height*.5 - (x*up.x + y*up.y + z*up.z)*focal/d, 1/d, v.argb());
    }

    private void triangle(Screen a, Screen b, Screen c, boolean fog) {
        int x0 = Math.max(0,(int)Math.floor(Math.min(a.x,Math.min(b.x,c.x))));
        int x1 = Math.min(width-1,(int)Math.ceil(Math.max(a.x,Math.max(b.x,c.x))));
        int y0 = Math.max(0,(int)Math.floor(Math.min(a.y,Math.min(b.y,c.y))));
        int y1 = Math.min(height-1,(int)Math.ceil(Math.max(a.y,Math.max(b.y,c.y))));
        if (x1 < x0 || y1 < y0) return;
        double area = (b.y-c.y)*(a.x-c.x) + (c.x-b.x)*(a.y-c.y);
        if (Math.abs(area) < .001) return;
        double du = (b.y-c.y)/area, dv = (c.y-a.y)/area;
        for (int y=y0; y<=y1; y++) {
            double u = du*(x0+.5-c.x) + (c.x-b.x)*(y+.5-c.y)/area;
            double v = dv*(x0+.5-c.x) + (a.x-c.x)*(y+.5-c.y)/area;
            for (int x=x0; x<=x1; x++,u+=du,v+=dv) {
                double w = 1-u-v;
                if (u<0 || v<0 || w<0) continue;
                int i = x+width*y;
                double d = u*a.depth + v*b.depth + w*c.depth;
                if (d <= depth[i]) continue;
                if (fog) {
                    double m = u*a.depth/d, n = v*b.depth/d, o = 1-m-n;
                    double alpha = ((a.color>>>24)*m + (b.color>>>24)*n + (c.color>>>24)*o)/255;
                    int color = blend(blend(a.color,b.color,n/Math.max(.0001,m+n)),c.color,o);
                    rgb[i] = blend(rgb[i], color, alpha);
                } else {
                    double distance = 1/d;
                    rgb[i] = distance < 21 ? a.color : blend(a.color, 0x172946,
                            Math.clamp((distance-21)/65, 0, .95));
                    depth[i] = (float)d;
                }
            }
        }
    }
}
