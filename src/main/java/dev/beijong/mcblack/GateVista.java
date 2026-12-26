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
        else vista.rift();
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

    private void rift() {
        horizon(0);
        glow(0, 14, 30, 140, 80, 0xede71c04);
        glow(0, 4, 17, 55, 55, 0xd5ff5109);
        for (int side : new int[]{-1, 1}) {
            // Light thrown above the ridge. The ember currents converge on the lintel.
            glow(side * 19, 19, -1, 36, 43, 0xc0ff1702);
            glow(side * 19, 19, -4, 14, 25, 0x9cff5608);
            glow(side * 19, 19, -4, 1.2, 55, 0xf9ffc967);
            glow(side * 19, 19, -4, 26, .55, 0xffffc247);
            for (int i = 0; i < 23; i++) {
                double x = side * (18 + noise(i)*16);
                double length = 21 + 50*noise(i-13);
                var base = new Section(x, 16, 6, .1 + noise(i+3), 0, 0x86ff4406, 0x01ff2401);
                join(base, new Section(x*1.9, length + 14, 15, 5, 0, 0x00ff2600, 0x00ff1400));
            }
            for (int j = 0; j < 8; j++) cascade(side, j);
        }
        for (int i = 0; i < 450; i++) {
            double side = i%2 == 0 ? -1 : 1;
            double a = (noise(i) + t * (.033 + .057*noise(i+87))) % 1.;
            double x = side * (18+p*3 + 12*noise(i-12) + 14*a*a + sin(17*a + i));
            double y = -26 + 83*a;
            double z = -18 + 39*noise(i+53);
            wash(x, y, z, .035 + .175*noise(i-30), .10 + .68*noise(i-7),
                    0xffffb12a, 0x76ff4704);
        }
        smoke();
    }

    // The lower lip pulls away first. Several braids of light follow the moving lip into the ravine.
    private void cascade(int side, int j) {
        Section rim = null, mantle = null, core = null;
        double start = 15 - noise(j)*1.8;
        double z = 1.7 - j*.35;
        for (int i = 0; i <= 40; i++) {
            double u = i/40.;
            double y = start - u * (49 + 4*noise(j));
            double split = sat(p*1.32 + .42*u - .32);
            double wave = sin(13*u - 4*t + j*.8) + .35*sin(29*u - 6*t + j);
            double base = 1.45 + j*2.08;
            double x = side * (base + split * (19.8 - j*1.32) + 9*u*u + wave*(.17 + u*.82));
            double depth = z - 13*u*u + .48*wave;
            double w = side * (1.3 - .55*split + .32*wave);
            double shine = .58 + .32*sin(18*u-6*t+j) + .1*sin(52*u - 12*t);
            var r = new Section(x-w*3, y, depth+.45, w*6, 0, 0x12ff1002, 0x90ff2b00);
            var m = new Section(x-w, y, depth, w*2, 0, 0xfaff7200, 0xf8c21600);
            var c = new Section(x-w*.81, y, depth-.15, w*(.28+shine), 0,
                    alpha(0xfff392, .55+.45*shine), 0x61ff8503);
            join(rim, r);
            join(mantle, m);
            join(core, c);
            rim = r;
            mantle = m;
            core = c;
        }
    }

    // Wide banks below the flight deck twist into two tapered, rolling streams at the sill.
    private void smoke() {
        for (int side : new int[]{-1,1}) {
            for (int j = 0; j < 3; j++) {
                for (int i = 0; i < 36; i++) {
                    double u = (i/36. + t*(.018 + p*.09) + j*.21) % 1;
                    double turn = 8*u + j*1.37 + 1.25*t;
                    double lift = p * u*u;
                    double span = (1 - u)*28 + 4;
                    double x = side * (span + (4 + 5*u)*cos(turn) + 4*sin(4*u));
                    double y = -26 + 3.6*sin(turn) + lift*17 - 4*j*(1-u);
                    double z = -54*(1-u) - 4 + 3*sin(turn + .6);
                    double scale = (1 - lift*.74) * (7 + 4*noise(i+41*j));
                    double density = sat((1-u)*16)*sat(u*8);
                    glow(x, y+scale*.28, z+.27, scale*1.4, scale, alpha(0xa4381e, .54*density));
                    glow(x, y, z, scale*1.38, scale, alpha(0x090814, .98*density));
                    glow(x+scale*.19, y-scale*.27, z-.4, scale, scale*.79, alpha(0x03030b, .91*density));
                }
            }
        }
    }
}
