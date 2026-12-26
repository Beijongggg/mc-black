package dev.beijong.mcblack;

import java.util.ArrayList;
import java.util.List;

/** World-space translucent geometry for both the client and the offline two-camera rehearsal. */
public final class FogMesh {
    public record Vertex(double x, double y, double z, int argb) {
        public int alpha() { return argb >>> 24; }
    }

    public record Quad(Vertex a, Vertex b, Vertex c, Vertex d) {}

    private final FogField field;
    private final BlackTide.Scene scene;
    private final List<Quad> quads = new ArrayList<>();

    private FogMesh(FogField field, BlackTide.Scene scene) {
        this.field = field;
        this.scene = scene;
    }

    public static List<Quad> capture(FogField field, BlackTide.Scene scene, double x, double y, double z) {
        var mesh = new FogMesh(field, scene);
        mesh.depth(x, y, z);
        mesh.surface(Math.floor(x), Math.floor(z));
        mesh.haze(x, y, z);
        if (field.beam() != null) mesh.lamp(field.beam());
        return List.copyOf(mesh.quads);
    }

    private static double clamp(double v) { return Math.clamp(v, 0, 1); }

    static int tint(int rgb, double opacity) {
        return ((int)(255 * clamp(opacity)) << 24) | rgb;
    }

    private void face(Vertex a, Vertex b, Vertex c, Vertex d) {
        if ((a.argb() | b.argb() | c.argb() | d.argb()) >>> 24 != 0) quads.add(new Quad(a,b,c,d));
    }

    // Sample individual blocks around the rescue. Gradually widen the same grid toward the horizon.
    private static int span(int n) {
        int wide = Math.max(0, Math.abs(n) - 20);
        return n + Integer.signum(n) * wide * wide / 6;
    }

    // Smooth world-space value noise. Drift the samples, not the tide or its hit tests.
    private static double ash(int x, int z) {
        int h = x * 0x1f123bb5 + z * 0x5f356495;
        h = (h ^ (h >>> 16)) * 0x45d9f3b;
        return ((h ^ (h >>> 16)) & 65535) / 65535.;
    }

    private static double cloud(double x, double z) {
        int i = (int)Math.floor(x), j = (int)Math.floor(z);
        double u = x-i, v = z-j;
        u *= u*(3-2*u);
        v *= v*(3-2*v);
        double a = (1-u)*ash(i,j) + u*ash(i+1,j);
        double b = (1-u)*ash(i,j+1) + u*ash(i+1,j+1);
        return (1-v)*a + v*b;
    }

    // A beam opens the surface. Deep below a broken street or past a ridge
    // its light still dies in the bank, even if the terrain ends in open sky.
    private void depth(double cx, double cy, double cz) {
        var tide = field.tide();
        if (cz > tide.frontZ() + 112) return;
        var previous = new Vertex[26];
        for (int j = 0; j < previous.length; j++) {
            var row = new Vertex[previous.length];
            double z = cz + j * 8 - 100;
            if (z > tide.frontZ() + 24) break;
            for (int i = 0; i < row.length; i++) {
                double x = cx + i * 8 - 100;
                double distance = Math.max(Math.abs(x-cx), Math.abs(z-cz));
                double depth = 20 - 16 * clamp((distance-64)/24);
                double y = Math.min(cy, tide.height(x,z)) - depth;
                double density = clamp((100-distance)/12) * clamp((tide.frontZ()+12-z)/8);
                int shade = 0x070d16 + (int)(cloud(x*.07, z*.07-tide.tick()*.01)*12)*0x010101;
                row[i] = new Vertex(x,y,z,tint(shade,density));
                if (i > 0 && j > 0) face(previous[i-1], row[i-1], row[i], previous[i]);
            }
            previous = row;
        }
    }

    private void surface(double cx, double cz) {
        final int radius = 39;
        var previous = new Vertex[2 * radius + 1];
        var wisps = new Vertex[previous.length];
        var tide = field.tide();
        double time = tide.tick() * .05;
        for (int j = -radius; j <= radius; j++) {
            double z = cz + span(j);
            if (z > tide.frontZ() + 256) break;
            var row = new Vertex[previous.length];
            var veil = new Vertex[previous.length];
            for (int i = 0; i < row.length; i++) {
                double x = cx + span(i - radius);
                double y = tide.height(x, z);
                double distance = Math.max(Math.abs(x-cx), Math.abs(z-cz));
                double fade = clamp((98-distance)/24) * (1-field.opening(scene,x,y,z));
                double edge = clamp(1-Math.abs(z-tide.frontZ())/6);
                double broad = cloud(.104*x+4.2, .104*z-.14*time);
                double billow = cloud(.28*x+2*broad+.08*time, .25*z-.43*time+broad);
                double fleck = cloud(.62*x-1.6*billow, .56*z-.75*time+2*broad);
                // Deep banks absorb light. Break the lit front into moving lobes
                // and shadowed pockets instead of outlining each height wave.
                double thickness = clamp(.52+.1*(y-tide.crestY())+.8*(broad-.5));
                double light = clamp(.66*billow+.35*fleck+.34*edge-.25*thickness);
                double scatter = light*light*(1-.5*clamp((distance-24)/50));
                int rgb = 0x060a11 + (int)(scatter*53)*0x010101 + (int)(scatter*11)*0x0102;
                double density = .89 + .09*thickness - .13*edge*fleck;
                row[i] = new Vertex(x,y,z,tint(rgb,density*fade));
                if (i > 0 && j > -radius) face(previous[i-1], row[i-1], row[i], previous[i]);

                // Sparse ash curls share the exact optical opening of the bank below.
                if (distance <= 26) {
                    double curl = clamp((fleck+.62*billow+.22*edge-1.03)*2.5);
                    double opacity = .32*curl*fade*clamp((26-distance)/6);
                    veil[i] = new Vertex(x,y+.18+curl*.88,z,tint(0x617184,opacity));
                    if (i > 0 && veil[i-1] != null && wisps[i] != null)
                        face(wisps[i-1],veil[i-1],veil[i],wisps[i]);
                }
            }
            wisps = veil;
            previous = row;
        }
    }

    // Eye-height haze for a camera beneath the surface. Each band has its own drifting gaps.
    private void haze(double cx, double cy, double cz) {
        var tide = field.tide();
        if (cy > tide.crestY() + 5 || cz > tide.frontZ() + 96) return;
        double time = tide.tick() * .05;
        for (double radius : new double[]{1.6, 3, 5, 9, 15, 24, 40}) {
            var previous = new Vertex[7];
            for (int i = 0; i <= 56; i++) {
                double angle = i * Math.PI * 2 / 56;
                double x = cx + Math.sin(angle) * radius;
                double z = cz + Math.cos(angle) * radius;
                double ceiling = tide.height(x, z);
                var column = new Vertex[previous.length];
                for (int j = 0; j < column.length; j++) {
                    double dy = j - 3;
                    double y = cy + dy * Math.abs(dy) * (1 + radius * .07);
                    double mist = Math.sin(.47*x + .93*y - .6*z + 1.8*time + Math.sin(x + time));
                    double density = clamp((ceiling - y) / 1.6) * (.54 + .22 * mist) * clamp(.26 + radius / 10);
                    if (density > 0) density *= 1 - field.opening(scene, x, y, z);
                    column[j] = new Vertex(x, y, z, tint(0x060c16, density));
                    if (i > 0 && j > 0) face(previous[j-1], previous[j], column[j], column[j-1]);
                }
                previous = column;
            }
        }
    }

    // Project rings of rays onto the *first* collision surface. A ray missing the world
    // may carry the shaft but never leaves a luminous disk suspended above the street.
    private void lamp(BlackTide.Beam lamp) {
        double dx = lamp.dx(), dy = lamp.dy(), dz = lamp.dz();
        double horizontal = Math.hypot(dx, dz);
        double ux = horizontal > 1e-6 ? dz / horizontal : 1;
        double uz = horizontal > 1e-6 ? -dx / horizontal : 0;
        double range = BlackTide.Beam.RANGE;
        // The beam has a finite initial radius. Sample the far disk and then the
        // lateral surface back toward the lamp. Each extra ray ends at its own
        // depth's rim, so it can hit a nearby ledge but cannot light a distant floor.
        double[] disk = {0, .21, .42, .6, .75, .84, .9, .95, .98, 1};
        // Shorten the spacing near the bulb where the angular span changes fastest.
        int bands = 20;
        var previous = new Ray[disk.length + bands];
        Vertex end = null;
        for (int i = 0; i <= 40; i++) {
            double angle = i * Math.PI / 20;
            double a = Math.cos(angle), b = Math.sin(angle);
            double rx = ux*a + dy*uz*b, ry = (dz*ux-dx*uz)*b, rz = uz*a - dy*ux*b;
            var row = new Ray[previous.length];
            for (int j = 0; j < row.length; j++) {
                double t = Math.min(1, (row.length - 1.0 - j) / bands);
                double depth = range * t * t * t;
                double r = BlackTide.Beam.radius(depth) * (j < disk.length ? disk[j] : 1);
                double x = lamp.x() + dx*depth + rx*r;
                double y = lamp.y() + dy*depth + ry*r;
                double z = lamp.z() + dz*depth + rz*r;
                var ray = row[j] = project(lamp, x, y, z);
                if (i > 0 && j > 0) patch(lamp, previous[j-1], previous[j], ray, row[j-1], 1);
                if (j == disk.length - 1) {
                    var stop = ray.spot() == null ? pull(lamp, x, y, z, 0) : ray.spot();
                    if (end != null) shaft(lamp, end, stop, angle);
                    end = stop;
                }
            }
            previous = row;
        }
    }

    // Split long rays for depth sorting against the sea. Different ray lengths at a
    // doorway must not join into a bright triangle extending through the wall.
    private void shaft(BlackTide.Beam lamp, Vertex a, Vertex b, double angle) {
        double sa = distance(lamp,a), sb = distance(lamp,b);
        double length = Math.min(sa,sb);
        if (length < .1) return;
        double flicker = .95 + .05 * Math.sin(angle*9 + field.tide().tick() * .11);
        var lastA = new Vertex(lamp.x(),lamp.y(),lamp.z(),tint(0xfff3c4,.127*flicker));
        var lastB = lastA;
        int bands = (int)Math.ceil(length/3);
        for (int i=1; i<=bands; i++) {
            double depth = i * length / bands;
            int shade = tint(0xffe6a2, (.044 + .081 * clamp(1 - depth/17)) * flicker);
            var p = along(lamp, a, depth/sa, shade);
            var q = along(lamp, b, depth/sb, shade);
            face(lastA,p,q,lastB);
            lastA = p;
            lastB = q;
        }
    }

    private static double distance(BlackTide.Beam lamp, Vertex v) {
        double x = lamp.x()-v.x(), y = lamp.y()-v.y(), z = lamp.z()-v.z();
        return Math.sqrt(x*x + y*y + z*z);
    }

    private static Vertex along(BlackTide.Beam lamp, Vertex v, double t, int color) {
        return new Vertex(lamp.x()+(v.x()-lamp.x())*t, lamp.y()+(v.y()-lamp.y())*t,
                lamp.z()+(v.z()-lamp.z())*t, color);
    }

    private static Vertex pull(BlackTide.Beam lamp, double x, double y, double z, int color) {
        // Bias toward the bulb so a projected face sits clear of the block itself.
        return new Vertex(x + (lamp.x()-x)*.0015, y + (lamp.y()-y)*.0015, z + (lamp.z()-z)*.0015, color);
    }

    // Keep the original ray endpoints. Interpolating the visible hits instead would
    // slide across a wall and can put part of the spot on its shadowed side.
    private record Ray(double x, double y, double z, Vertex spot) {}

    private Ray project(BlackTide.Beam lamp, double x, double y, double z) {
        var hit = scene.trace(lamp,x,y,z);
        if (hit == null) return new Ray(x,y,z,null);
        double radial = lamp.radial(hit.x(), hit.y(), hit.z());
        // The near aperture can graze the airframe. Form the bright rim only
        // after the light has travelled beyond the bulb's own radius.
        double depth = (hit.x()-lamp.x())*lamp.dx() + (hit.y()-lamp.y())*lamp.dy() + (hit.z()-lamp.z())*lamp.dz();
        double rim = clamp(1 - Math.abs(radial - .89)*8) * clamp(depth / BlackTide.Beam.radius(0) - 1);
        double glow = .45 - .27*radial + .085*rim;
        int color = tint(0xffd17d, clamp((1 - radial)*13) * glow);
        return new Ray(x,y,z,pull(lamp,hit.x(),hit.y(),hit.z(),color));
    }

    private Ray between(BlackTide.Beam lamp, Ray a, Ray b) {
        return project(lamp, (a.x()+b.x())*.5, (a.y()+b.y())*.5, (a.z()+b.z())*.5);
    }

    private void patch(BlackTide.Beam lamp, Ray p, Ray q, Ray r, Ray s, int depth) {
        Vertex a = p.spot(), b = q.spot(), c = r.spot(), d = s.spot();
        if (a == null && b == null && c == null && d == null) return;
        if (a != null && b != null && c != null && d != null && spot(lamp,a,b,c,d)) return;
        // Only refine a cell where the beam straddles a silhouette. Never connect
        // two different faces, even at the finest level.
        if (depth == 0) {
            clip(lamp, new Ray[]{p,q,r,s});
            return;
        }
        Ray pq = between(lamp,p,q), qr = between(lamp,q,r);
        Ray rs = between(lamp,r,s), sp = between(lamp,s,p);
        Ray mid = between(lamp,pq,rs);
        patch(lamp,p,pq,mid,sp,depth-1);
        patch(lamp,pq,q,qr,mid,depth-1);
        patch(lamp,mid,qr,r,rs,depth-1);
        patch(lamp,sp,mid,rs,s,depth-1);
    }

    // Split a straddling cell at each change of surface. Refine the boundary
    // along the crossing edges only, without densifying the whole lamp grid.
    private void clip(BlackTide.Beam lamp, Ray[] ring) {
        int start = 0;
        while (start < 4 && connected(ring[start],ring[(start+3)%4])) start++;
        int end = start + 4;
        if (start == 4) return;
        while (start < end) {
            int last = start;
            while (last+1 < end && connected(ring[last%4],ring[(last+1)%4])) last++;
            Ray first = ring[start%4];
            if (first.spot() != null) {
                Vertex anchor = edge(lamp, first, ring[(start+3)%4]);
                Vertex prev = first.spot();
                for (int i = start+1; i <= last+1; i++) {
                    Vertex next = i > last ? edge(lamp, ring[last%4], ring[i%4]) : ring[i%4].spot();
                    spot(lamp,anchor,prev,next,anchor);
                    prev = next;
                }
            }
            start = last+1;
        }
    }

    private Vertex edge(BlackTide.Beam lamp, Ray inside, Ray outside) {
        for (int step=0; step<6; step++) {
            Ray mid = between(lamp,inside,outside);
            if (connected(inside,mid)) inside = mid;
            else outside = mid;
        }
        return inside.spot();
    }

    private static boolean connected(Ray p, Ray q) {
        Vertex a = p.spot(), b = q.spot();
        if (a == null || b == null) return a == b;
        return Math.abs(a.x()-b.x()) < 1e-7 || Math.abs(a.y()-b.y()) < 1e-7 || Math.abs(a.z()-b.z()) < 1e-7;
    }

    private boolean spot(BlackTide.Beam lamp, Vertex a, Vertex b, Vertex c, Vertex d) {
        // Identify the actual struck block face, including clipped triangles.
        double normal;
        if (coplanar(a.x(),b.x(),c.x(),d.x())) normal = Math.abs(a.x()-lamp.x());
        else if (coplanar(a.y(),b.y(),c.y(),d.y())) normal = Math.abs(a.y()-lamp.y());
        else if (coplanar(a.z(),b.z(),c.z(),d.z())) normal = Math.abs(a.z()-lamp.z());
        else return false;
        face(diffuse(lamp,a,normal), diffuse(lamp,b,normal), diffuse(lamp,c,normal), diffuse(lamp,d,normal));
        return true;
    }

    private static Vertex diffuse(BlackTide.Beam lamp, Vertex v, double normal) {
        // Only attenuate grazing rays. Preserve the original spot at normal incidence.
        double incidence = normal / Math.max(.001, distance(lamp,v));
        if (incidence >= .4) return v;
        return new Vertex(v.x(),v.y(),v.z(), ((int)(v.alpha()*incidence/.4) << 24) | (v.argb() & 0xffffff));
    }

    private static boolean coplanar(double a, double b, double c, double d) {
        return Math.abs(a-b) + Math.abs(a-c) + Math.abs(a-d) < .001;
    }

    /** Windblown ash kicked up by actual pursuers. Never replace or hide their attack animations. */
    public static List<Quad> wake(FogField field, double x, double y, double z, double stride) {
        var tide = field.tide();
        if (tide.height(x,z) < y) return List.of();
        var wisps = new ArrayList<Quad>(4);
        for (int i = 0; i < 4; i++) {
            double phase = stride * .39 + i * 2.4;
            double t = (tide.tick() * .061 + i * .25) % 1;
            double dx = Math.cos(phase) * (.28 + t * .21);
            double dz = Math.sin(phase) * (.28 + t * .21);
            double h = y + .06 + .54 * t;
            int color = tint(0x8292a4, (1 - t) * .51);
            var a = new Vertex(x+dx, h, z+dz, color);
            var b = new Vertex(x+dx-.42*dz, h, z+dz+.42*dx, color);
            var c = new Vertex(x+dx-.54*dz, h+.27, z+dz+.54*dx, 0x8292a4);
            var d = new Vertex(x+dx-.29*dz, h+.21, z+dz+.29*dx, 0x8292a4);
            wisps.add(new Quad(a,b,c,d));
        }
        return wisps;
    }
}
