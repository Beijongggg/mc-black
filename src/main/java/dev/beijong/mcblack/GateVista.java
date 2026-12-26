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
        // Fade into the native sky at the edge of the valley, including for an oblique approach.
        int fire = alpha(0xd72a0a, .97 * (1 - night));
        int twilight = alpha(0x23091b, .91 * (1 - night));
        int dusk = alpha(0x03031b, .98 * night);
        wash(0, -140, 65, 1600, 162, twilight, twilight);
        wash(0, 22, 65, 1600, 98, twilight, 0x0010091c);
        wash(0, -105, 56, 1600, 104, alpha(0xfa4009, 1-night), fire);
        int high = alpha(0xa31d08, .647 * (1-night));
        wash(0, -1, 56, 1600, 20, fire, high);
        wash(0, 19, 56, 1600, 40, high, 0x003a0204);
        wash(0, -110, 51, 1600, 150, alpha(0x240c3e, .98*night), dusk);
        wash(0, 40, 51, 1600, 120, dusk, 0x0003031b);
        for (int j = 0; j < 3; j++) {
            Section previous = null;
            for (int i = -60; i <= 60; i++) {
                double x = 2.5 * i;
                double top = 5 + 3 * j + 17 * sin(.07*x + 5*j) + 12 * noise(i + 100*j);
                var s = new Section(x, -42, 46 - j*3, 0, top + 42,
                        alpha(0x1a0b18, .97), alpha(night > .5 ? 0x131134 : 0x451220, .43 + .21*j));
                join(previous, s);
                previous = s;
            }
        }
    }

    private int reflection(int row, double night) {
        double distance = sat((row + 7) / 9.);
        return night > .01 ? alpha(0x110b2a, night * (.66 + .20 * distance))
                : alpha(0xff4100, .29 * distance);
    }

    private void eclipse() {
        double night = sat(p * 2.2);
        horizon(night);
        // The sea catches the passing front. Its edge overlaps the rock faces instead of ending in midair.
        for (int i = -14; i < 18; i++) {
            int near = reflection(i, night);
            int far = reflection(i+1, night);
            double z = i * 5;
            out.vertex(-110, -24.88, z, near);
            out.vertex(110, -24.88, z, near);
            out.vertex(110, -24.88, z+5, far);
            out.vertex(-110, -24.88, z+5, far);
        }
        for (int side : new int[]{-1,1}) {
            glow(side * 22, -15, -1, 39, 74, alpha(0xff4007, .68 * (1 - night)));
            glow(side * 30, 14, -.4, 32, 43, alpha(0x5d2bd4, .24 * night));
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
        double radius = 15.6 * sqrt(bloom);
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
                glow(x,y,1.1,.76,.76,0x996c8dff);
                glow(x,y,.93,.045,.39,0xf4f3ffff);
                glow(x,y,.93,.31,.04,0xf4f3ffff);
            }
        }
        for (int j = 0; j < 7; j++) {
            Section last = null;
            for (int i = 0; i <= 72; i++) {
                double u = i/72.;
                double a = j*2*PI/7 + noise(j)*.39 + t*.16 + u*(2.45 + noise(42-j));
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
            glow(side * radius, 0, -.5, 27*bloom, .42, 0x9796cfff);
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
        glow(0, 14, 30, 140, 80, 0x9be71c04);
        glow(0, 4, 17, 55, 55, 0x79ff5109);
        for (int side : new int[]{-1, 1}) {
            // Light thrown above the ridge. The ember currents converge on the lintel.
            glow(side * 19, 19, -1, 36, 43, 0xafff1702);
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
        double phase = noise(29*j + side*7)*PI*2;
        double start = 15 - noise(j)*1.8;
        double z = 1.7 - j*.35;
        for (int i = 0; i <= 40; i++) {
            double u = i/40.;
            double y = start - u * (49 + 4*noise(j));
            double split = sat(p*1.32 + .42*u - .32);
            double wave = sin(13*u - 4*t + phase) + .48*sin(29*u - 6*t + j + phase)
                    + .17*sin(64*u - 12*t + phase);
            double base = 1.45 + j*2.08;
            double x = side * (base + split * (19.8 - j*1.32) + 9*u*u + wave*(.42 + u*.91));
            double depth = z - 13*u*u + .48*wave;
            double w = side * (1.39 - .58*split + .42*wave);
            double shine = .44 + .34*sin(18*u-6*t+j) + .2*sin(52*u - 12*t + j*4);
            var r = new Section(x-w*3, y, depth+.45, w*6, 0, 0x04ff1002, 0x33ff2b00);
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
                    double u = (i/36. + t*(.018 + p*.09) + j*.21 + side*.06 + 1) % 1;
                    double turn = 8*u + j*1.37 + 1.25*t + side*.78;
                    double lift = p * u*u;
                    double span = (1 - u)*28 + 4;
                    double x = side * (span + (5 + 3*u)*cos(turn) + 3*sin(4*u) + 2*sin(i*34.));
                    double y = -26 + 4.6*sin(turn) + lift*17 - 4*j*(1-u) + 2*sin(i*17.);
                    double z = -54*(1-u) - 4 + 3*sin(turn + .6);
                    double scale = (1 - lift*.61) * (4.5 + 5*noise(i+41*j));
                    double density = sat((1-u)*16)*sat(u*8);
                    glow(x, y+scale*.28, z+.27, scale*1.4, scale, alpha(0x953317, .24*density));
                    glow(x, y, z, scale*1.38, scale, alpha(0x100d1a, .95*density));
                    glow(x+scale*.19, y-scale*.27, z-.4, scale, scale*.79, alpha(0x03030b, .91*density));
                }
            }
            // Thin strands tie the rolling banks to the sill. Leave the centre open for the pilot.
            for (int j = 0; j < 19; j++) {
                Section last = null;
                double phase = noise(side * 23 + j) * PI * 2;
                for (int i = 0; i <= 48; i++) {
                    double u = i / 48.;
                    double curl = phase + 7 * u - t * 1.8;
                    double x = side * ((1-u)*26 + 4 + (5-3*u)*cos(curl) + 4*sin(u*4.5 + side*.73));
                    double y = -28 + 4*sin(curl) + 1.7*cos(3*curl) + u*u*18;
                    double w = sin(u*PI) * (j%4 == 0 ? .26 : 1.7);
                    double pulse = p * sin(u*PI) * (.63 + .27*cos(20*u-6*t+phase));
                    int edge = alpha(j%4 == 0 ? 0xd36534 : 0x050410, pulse);
                    var next = new Section(x, y, -43*(1-u)-5, w*sin(curl), w, edge, 0x00090816);
                    join(last, next);
                    last = next;
                }
            }
        }
    }
}
