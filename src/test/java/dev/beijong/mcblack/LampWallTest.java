package dev.beijong.mcblack;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LampWallTest {
    @Test void lightReachesTheHighLedgeBesideTheAxisWithoutOvershootingOnTheStreet() {
        var lamp = new BlackTide.Beam(.5,20,.5,0,-1,0);
        var field = new FogField();
        field.receive(new BlackTide(10,20,2), lamp);
        BlackTide.Scene street = (source,x,y,z) -> {
            if (y > 16) return null;
            double t = 4 / (20-y);
            double wx = .5 + (x-.5)*t, wz = .5 + (z-.5)*t;
            if (wx >= 2 && wx <= 3 && wz >= 0 && wz <= 1)
                return new BlackTide.Hit(wx,16,wz);
            if (y > 0) return null;
            t = 20 / (20-y);
            return new BlackTide.Hit(.5+(x-.5)*t, 0, .5+(z-.5)*t);
        };
        var patches = FogMesh.capture(field, street, .5,20,.5).stream()
                .filter(q -> (q.a().argb() >> 16 & 255) > 220 && q.a().alpha() > 40).toList();
        for (double x : new double[]{2.25, 2.5}) {
            assertTrue(lamp.lit(street, x,16.01,.5));
            assertTrue(patches.stream().anyMatch(q -> Math.abs(q.a().y()-16) < .02
                    && contains(q,x,.5,true)), "unlit ledge at x=" + x);
        }
        assertTrue(patches.stream().anyMatch(q -> q.a().y() < .04 && contains(q,-5,.5,true)));
        assertFalse(patches.stream().anyMatch(q -> q.a().y() < .04 && contains(q,-5.5,.5,true)));
    }

    @Test void beamReachesTheLipOfTheBrickWallWithoutFillingItsShadow() {
        // Same street as the client fixture, with pavement at y=0.
        var lamp = new BlackTide.Beam(.5,14,-11.5,0,-14,12);
        var field = new FogField();
        field.receive(new BlackTide(101,12,3), lamp);
        BlackTide.Scene street = (light,x,y,z) -> {
            double t = z >= -2 ? 9.5 / (z+11.5) : Double.POSITIVE_INFINITY;
            double wx = .5 + (x-.5)*t, wy = 14 + (y-14)*t;
            if (t <= 1 && wx >= 1 && wx <= 6 && wy >= 0 && wy <= 6)
                return new BlackTide.Hit(wx,wy,-2);
            // The one-block-thick wall also has a visible side at x=1.
            if (x >= 1) {
                t = .5 / (x-.5);
                double sy = 14+(y-14)*t, sz = -11.5+(z+11.5)*t;
                if (sy >= 0 && sy <= 6 && sz >= -2 && sz <= -1)
                    return new BlackTide.Hit(1,sy,sz);
            }
            if (y > 0) return null;
            t = 14 / (14-y);
            return new BlackTide.Hit(.5 + (x-.5)*t, 0, -11.5 + (z+11.5)*t);
        };
        var mesh = FogMesh.capture(field, street, .5,1.62,-3.5);
        var side = mesh.stream().filter(q -> Stream.of(q.a(),q.b(),q.c(),q.d())
                .allMatch(v -> Math.abs(v.x()-1) < .001 && v.z() > -2 && v.z() < -1))
                .flatMap(q -> Stream.of(q.a(),q.b(),q.c(),q.d()))
                .filter(v -> (v.argb() >> 16 & 255) > 220).toList();
        assertTrue(side.stream().anyMatch(v -> v.alpha() > 0), "missing grazing light on the side");
        int peak = side.stream().mapToInt(FogMesh.Vertex::alpha).max().orElseThrow();
        assertTrue(peak <= 16, "bright stripes on the grazing face: " + peak);
        var patches = mesh.stream()
                .filter(q -> (q.a().argb() >> 16 & 255) > 220 && q.a().alpha() > 40).toList();
        // The lamp faces the wall's front at z=-2. The point 15 cm inside the edge
        // is in direct view of the bulb. A one-block pavement patch underneath is in shadow.
        assertTrue(patches.stream().anyMatch(q -> Math.abs(q.a().z()+2) < .04
                && contains(q, 1.15, 3, false)), "dark notch on the exposed wall");
        for (int height=1; height<=4; height++) {
            double y = height;
            assertTrue(patches.stream().anyMatch(q -> Math.abs(q.a().z()+2) < .04
                    && contains(q,1.03,y,false)), "jagged edge at " + y);
        }
        assertFalse(patches.stream().anyMatch(q -> q.a().y() < .04
                && contains(q,3.5,.5,true)), "light leaking behind the wall");
        // The copilot fixture places a red nose block half a block ahead of the bulb.
        BlackTide.Scene nose = (source,x,y,z) -> {
            if (z < -11) return null;
            double t = .5 / (z+11.5);
            double nx = .5+(x-.5)*t, ny = 14+(y-14)*t;
            return nx >= 1 && nx <= 2 && ny >= 14 && ny <= 15 ? new BlackTide.Hit(nx,ny,-11) : null;
        };
        var red = FogMesh.capture(field,nose,.8,15.62,-11.5).stream()
                .flatMap(q -> Stream.of(q.a(),q.b(),q.c(),q.d()))
                .filter(v -> Math.abs(v.z()+11) < .001 && v.x() > 1.6 && v.y() >= 14 && v.alpha() > 40)
                .toList();
        assertFalse(red.isEmpty());
        assertTrue(red.stream().allMatch(v -> v.alpha() <= 60), "rim stripes on the nose");
    }

    private static boolean contains(FogMesh.Quad q, double x, double y, boolean floor) {
        var points = new FogMesh.Vertex[]{q.a(),q.b(),q.c(),q.d(),q.a()};
        boolean inside = false;
        for (int i=1; i<points.length; i++) {
            var a = points[i-1];
            var b = points[i];
            double lo = floor ? a.z() : a.y(), hi = floor ? b.z() : b.y();
            if ((lo > y) != (hi > y) && x < a.x() + (b.x()-a.x()) * (y-lo)/(hi-lo)) inside = !inside;
        }
        return inside;
    }
}
