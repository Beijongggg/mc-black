package dev.beijong.mcblack;

import static java.lang.Math.*;

/** Gate-local geometry. Pairs of gradients stay in the world, in front of the sky but behind the crew. */
public final class GateVista {
    @FunctionalInterface
    public interface Surface {
        void vertex(double x, double y, double z, int argb);
    }

    private final Surface out;
    private final double p;
    private final double t;

    private GateVista(double progress, double age, Surface out) {
        this.p = progress;
        this.t = age * .05;
        this.out = out;
    }

    public static void draw(GateScene scene, double progress, double age, Surface out) {
        var vista = new GateVista(progress, age, out);
        if (scene == GateScene.END) vista.eclipse();
    }

    private static double sat(double n) { return clamp(n, 0., 1.); }
    private static double noise(int i) {
        double n = sin(i * 73.43 + 17.54) * 43758.5453;
        return n - floor(n);
    }

    private static int alpha(int rgb, double opacity) {
        return rgb | ((int)(255 * sat(opacity)) << 24);
    }

    // A strip can taper or turn between two sections. A zero-alpha edge feathers into the next layer.
    private record Section(double x, double y, double z, double dx, double dy, int a, int b) {
        void emit(Surface out, boolean right) {
            if (right) out.vertex(x + dx, y + dy, z, b);
            else out.vertex(x, y, z, a);
        }
    }

    private void join(Section l, Section r) {
        if (l == null) return;
        l.emit(out, false);
        l.emit(out, true);
        r.emit(out, true);
        r.emit(out, false);
    }

    private void wash(double x, double y, double z, double width, double height, int bottom, int top) {
        join(new Section(x - width/2, y, z, 0, height, bottom, top),
             new Section(x + width/2, y, z, 0, height, bottom, top));
    }

    private void glow(double x, double y, double z, double w, double h, int color) {
        if ((color >>> 24) == 0) return;
        Section last = null;
        for (int i = 0; i <= 12; i++) {
            double a = i * PI / 6;
            var next = new Section(x, y, z, w * cos(a), h * sin(a), color, color & 0xffffff);
            join(last, next);
            last = next;
        }
    }

    // A distant uneven horizon, with the brightest band at the shore. The flanks reach past both cliffs.
    private void horizon(double night) {
        int fire = alpha(0xe42c10, .94 * (1 - night));
        int dusk = alpha(0x0b0824, .99 * night);
        wash(0, -95, 65, 580, 240, 0xff300e21, 0xff120f24);
        wash(0, -72, 56, 490, 100, 0xfffc3806, fire);
        wash(0, 28, 56, 490, 110, fire, 0x002d0610);
        wash(0, -90, 51, 490, 210, dusk, alpha(0x01041c, night));
        for (int j = 0; j < 3; j++) {
            Section previous = null;
            for (int i = -60; i <= 60; i++) {
                double x = 2.5 * i;
                double top = 5 + 3 * j + 17 * sin(.07*x + 5*j) + 12 * noise(i + 100*j);
                var s = new Section(x, -42, 46 - j*3, 0, top + 42,
                        alpha(0x1a0b18, .97), alpha(0x210f24, .38 + .21*j));
                join(previous, s);
                previous = s;
            }
        }
    }

    private void eclipse() {
        double night = sat(p * 2.2);
        horizon(night);
        // The sea catches the passing front. Its edge overlaps the rock faces instead of ending in midair.
        for (int i = -14; i < 18; i++) {
            int near = alpha(0x07041c, night * .84);
            int far = alpha(0x210722, night * .93);
            double z = i * 5;
            out.vertex(-110, -24.88, z, near);
            out.vertex(110, -24.88, z, near);
            out.vertex(110, -24.88, z+5, far);
            out.vertex(-110, -24.88, z+5, far);
        }
        for (int side : new int[]{-1,1}) {
            glow(side * 22, -15, -1, 39, 74, alpha(0xff4007, .68 * (1 - night)));
            glow(side * 30, 14, -7, 40, 45, alpha(0x5d2bd4, .46 * night));
        }
        if (p <= 0) return;
        double bloom = sat((p - .08) / .87);
        // Dust ejected at the leading edge of the eclipse crosses the landscape ahead of the stars.
        for (int side : new int[]{-1,1}) {
            double front = side * (20 + 74 * p);
            glow(front, 0, -6, 28, 85, alpha(0x7561ff, sin(PI*p) * .74));
            glow(front, -12, -6, 7, 39, alpha(0xc4cbff, sin(PI*p) * .9));
        }
        if (bloom == 0) return;
        double radius = 17.3 * sqrt(bloom);
        orbit(0, radius, 2, 0xff020219, 0xff130733);
        glow(0, 0, 1.9, radius, radius*.83, 0xed010315);
        // Warped star trails are anchored to the opening and retain their parallax on approach.
        for (int i = 0; i < 780; i++) {
            double angle = 2*PI * noise(3*i) + t*.035;
            double r = sqrt(noise(3*i + 1)) * radius * .97;
            double x = r * cos(angle), y = r * sin(angle);
            double size = .02 + .085 * pow(noise(3*i+2), 6);
            int light = alpha(i%3 == 0 ? 0x93bfff : 0xf0fbff, .76 + .24*sin(i + t*2));
            wash(x, y, .95, size*1.8, size*1.8, light, light);
            if (i%32 == 0) {
                glow(x,y,1.1,.76,.76,0x776c8dff);
                glow(x,y,.93,.045,.39,0xf4f3ffff);
                glow(x,y,.93,.31,.04,0xf4f3ffff);
            }
        }
        for (int j = 0; j < 7; j++) {
            Section last = null;
            for (int i = 0; i <= 72; i++) {
                double u = i/72.;
                double a = j*2*PI/7 + t*.16 + u*2.9;
                double r = (.06 + .88*u)*radius;
                double w = sin(u*PI) * (1.2 + .9*sin(j));
                var s = new Section(r*cos(a),r*sin(a),1.45, w*cos(a),w*sin(a),
                        alpha(j%2 == 0 ? 0x538bff : 0xce5bff, .38*sin(u*PI)), 0x00122dda);
                join(last, s);
                last = s;
            }
        }
        orbit(radius*.60, radius*.955, 1.2, 0x001c34d0, 0x991464ff);
        orbit(radius*.955, radius, 1.05, 0xff598dff, 0xffeeffff);
        orbit(radius, radius + 3.6, .8, 0xe89bccff, 0x005a2eff);
        orbit(radius + .75, radius + .90, .65, 0xab8b75ff, 0xeefbdcff);
        for (int side : new int[]{-1,1}) {
            glow(side * radius, 0, -.5, 28*bloom, .52, 0xf096cfff);
            glow(side * radius, 0, -.55, 5*bloom, 7*bloom, 0x907963ff);
        }
    }

    private void orbit(double inner, double outer, double z, int low, int high) {
        Section previous = null;
        for (int i = 0; i <= 96; i++) {
            double a = i*PI/48;
            var s = new Section(inner*cos(a), inner*sin(a), z,
                    (outer-inner)*cos(a), (outer-inner)*sin(a), low, high);
            join(previous, s);
            previous = s;
        }
    }
}
