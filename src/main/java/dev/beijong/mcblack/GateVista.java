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
        risingDebris();
        double bloom = sat((p - .08) / .87);
        // Dust ejected at the leading edge of the eclipse crosses the landscape ahead of the stars.
        for (int side : new int[]{-1,1}) {
            double front = side * (20 + 74 * p);
            glow(front, 0, -6, 28, 85, alpha(0x7561ff, sin(PI*p) * .74));
            glow(front, -12, -6, 7, 39, alpha(0xc4cbff, sin(PI*p) * .9));
        }
        if (bloom == 0) return;
        double radius = 15.95 * sqrt(bloom);
        // The interior curves away from the rim. The centre and lip separate when approached at an angle.
        orbit(0, radius, 23, 0xff020318, 0xff100629);
        for (int i = 0; i < 96; i++) {
            double a = i*PI/48, b = (i+1)*PI/48;
            out.vertex(radius*cos(a), radius*sin(a), 23, 0xff100629);
            out.vertex(radius*cos(b), radius*sin(b), 23, 0xff100629);
            out.vertex(radius*cos(b), radius*sin(b), .55, 0xff243783);
            out.vertex(radius*cos(a), radius*sin(a), .55, 0xff243783);
        }
        nebula(radius);
        starField(radius);
        orbit(radius*.56, radius, .55, 0x001c34d0, 0x742845b1);
        for (int i = 0; i < 11; i++) crest(radius, i);
        // The impact crosses the ring once and yields the centre to the pilot.
        double flash = pow(sin(PI * p), 9);
        for (int side : new int[]{-1,1}) {
            glow(side * radius, 0, -.5, 28*bloom, .47, alpha(0xbbdcff, .93*flash));
            glow(side * radius, 0, -.55, 5*bloom, 7*bloom, alpha(0x9676ff, .84*flash));
        }
    }

    // Smaller fragments around the blocks remain visible beyond the display entity tracking range.
    private void risingDebris() {
        for (int i = 0; i < 38; i++) {
            int side = i % 2 == 0 ? 1 : -1;
            double size = .45 + 2.1*noise(i+24);
            double x = side*(23 + 16*noise(i+34) - p*2);
            double z = 7 + 24*noise(i+64);
            double y = -25 + (17 + 42*noise(i+5))*p + p*sin(t*1.2+i);
            double wake = sin(PI*p);
            glow(x, y+size, z+1, size*2.35, 3*size, alpha(0x725cea, .45*p));
            glow(x, y-4, z+.5, size*.54, 14, alpha(0x9358ed, wake*.72));
            for (int j = 0; j < 5; j++) {
                double w = j == 0 ? size : size*(.18 + .52*noise(i*13+j));
                double dx = j == 0 ? 0 : size*(noise(9*i+j)-.5)*2.2;
                double dy = j == 0 ? 0 : size*(noise(7*i+j)-.6)*2.8;
                double left = x+dx-w*.5;
                wash(left+w*.5, y+dy, z-j*.1, w, w, alpha(0x281a39, p), alpha(0x110e23, p));
                wash(left+w*.48, y+dy+w*.89, z-j*.1-.01, w*.95, w*.11,
                        alpha(0x574195, p), alpha(0xa68ef6, p));
                if (j > 0) wash(left, y+dy-2*j*p, z, .16, .19,
                        alpha(0xff7334, p), alpha(0xffcc78, p));
            }
        }
    }

    // A dusty, slanting galactic plane. Cool and hot knots move as one band, split by a dark lane.
    private void nebula(double radius) {
        double angle = .58 + .12*sin(t*.21);
        for (int i = 0; i < 175; i++) {
            double x = (noise(i*7)*2-1)*radius*.87;
            double width = 1 - abs(x)/radius;
            double offset = sin(4*x/radius)*radius*.12;
            double y = offset + (noise(i*7+1) - .5)*radius*.67*width;
            double size = radius*(.05 + noise(i+82)*.31)*width;
            int tint = i%4 == 0 ? 0xde83c2 : x > 0 ? 0x2477e8 : 0x6d42c9;
            if (i >= 130) {
                y = offset + (noise(i*7+2)-.5)*radius*.12*width;
                size *= .46;
                tint = 0x03051d;
            }
            glow(x*cos(angle)-y*sin(angle), x*sin(angle)+y*cos(angle), i < 130 ? 19 : 16,
                    size, size*.84, alpha(tint, i < 130 ? .23 : .52));
        }
    }

    private void starField(double radius) {
        for (int i = 0; i < 1450; i++) {
            double depth = noise(i+63);
            double angle = 2*PI*noise(3*i) + t*(.025 - depth*.021);
            double r = sqrt(noise(3*i + 1))*radius*.97;
            double x = r*cos(angle), y = r*sin(angle), z = 1 + 14*depth;
            double size = .013 + .065*pow(noise(3*i+2), 7);
            int light = alpha(i%3 == 0 ? 0x93bfff : 0xf0fbff, .76 + .24*sin(i + t*2));
            if (i%43 == 0) {
                glow(x,y,z,.64,.64,0x896c8dff);
                glow(x,y,z,.035,.26,0xecf3ffff);
                glow(x,y,z,.21,.035,0xecf3ffff);
            }
            wash(x, y, z, size*1.8, size*1.8, light, light);
        }
    }

    // Short arcs with unequal lengths leave shadow on the rim. The aperture itself stays circular.
    private void crest(double radius, int layer) {
        double phase = noise(51*layer)*2*PI + t*(.24 + .13*noise(layer));
        Section last = null, halo = null;
        for (int i = 0; i <= 64; i++) {
            double u = i/64.;
            double a = phase + u*(1.4 + noise(layer+4)*1.9);
            double light = pow(sin(PI*u), 2);
            double r = radius*(1 - .07*noise(layer-17)*(1-u) + .008*sin(a*6 - t*3));
            double w = light*(.18 + .6*noise(layer));
            double x = cos(a), y = sin(a);
            var edge = new Section(r*x, r*y, .37, w*x, w*y,
                    alpha(layer%2==0 ? 0x70e0ff : 0xb89cff, light), 0x00684cfb);
            var aura = new Section((r+w)*x, (r+w)*y, .42, -3.4*x, -3.4*y,
                    alpha(layer%2==0 ? 0x1368ff : 0x7445ef, .6*light), 0x0005247a);
            join(halo, aura);
            join(last, edge);
            last = edge;
            halo = aura;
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
        glow(0, 14, 30, 140, 80, 0x67e71c04);
        glow(0, 4, 17, 55, 55, 0x46ff5109);
        for (int side : new int[]{-1, 1}) {
            // Light thrown above the ridge. The ember currents converge on the lintel.
            glow(side * 19, 19, -1, 36, 43, 0xafff1702);
            glow(side * 19, 19, -4, 14, 25, 0x9cff5608);
            glow(side * 19, 19, -4, 1.1, 31, 0xbcffb347);
            glow(side * 19, 19, -4, 11, .42, 0xceffc247);
            for (int i = 0; i < 23; i++) {
                double x = side * (18 + noise(i)*16);
                double length = 21 + 50*noise(i-13);
                var base = new Section(x, 16, 6, .1 + noise(i+3), 0, 0x86ff4406, 0x01ff2401);
                join(base, new Section(x*1.9, length + 14, 15, 5, 0, 0x00ff2600, 0x00ff1400));
            }
            cascade(side);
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

    private record Pool(double x, double y, double z, int color) {
        void emit(Surface out) { out.vertex(x, y, z, color); }
    }

    // Sample the whole sheet once per grid point so adjacent cracks and coalescing streams share edges.
    private void cascade(int side) {
        for (int j = 0; j < 4; j++) {
            glow(side*(22 + 4*j), -21 + 6*j, -7*j, 17, 32,
                    alpha(0xf93d04, (.13 + .28*p)*(.9 + .1*sin(t*4+j))));
        }
        Pool[] row = new Pool[41];
        for (int i = 0; i <= 82; i++) {
            Pool left = null, aboveLeft = null;
            double u = i/82.;
            double wave = sin(9*u - 1.8*t + side) + .33*sin(23*u - 4*t + side*3);
            double split = sat(p*(1.03 + u*.55 + .08*wave) - .01);
            double bank = split*(21 + wave + side*.55) + 8*pow(u, 4) - .1;
            double width = 18.8 - 7.3*split + .85*sin(u*13 + side*4);
            for (int j = 0; j < row.length; j++) {
                double v = j/40.;
                // Follow the current, accelerating downwards. Shear breaks the skin into drifting plates.
                double flow = 10*log1p(u*1.8) - 2.4*t + side*5;
                double cross = v*6 + .43*sin(flow*.87 + v*4) + .11*sin(2*flow + v*9);
                double crust = field(cross, flow) + .46*field(2.4*cross, 2.1*flow)
                        + .19*field(5.2*cross, 5*flow);
                double heat = .9 - 1.24*abs(crust-.77) + .12*sin(cross*3 + flow);
                double x = side*(bank + v*width + .41*v*wave);
                double y = 16 - 52*u;
                double z = 2 - 15*u*u + .53*wave + .24*crust - split*4*v;
                double spray = sat((u + .07*crust - .08*v)*14);
                double opacity = sat((1-u)*10)*sat((1-v)*14)*(1-split+split*spray);
                var point = new Pool(x, y, z, lava(heat, opacity));
                if (i > 0 && j > 0) {
                    aboveLeft.emit(out);
                    row[j].emit(out);
                    point.emit(out);
                    left.emit(out);
                }
                aboveLeft = row[j];
                left = row[j] = point;
            }
        }
    }

    private static double field(double x, double y) {
        int col = (int)floor(x), row = (int)floor(y);
        int a = col + row*137;
        double u = x - col, v = y - row;
        u *= u*(3-2*u);
        v *= v*(3-2*v);
        return (1-v)*((1-u)*noise(a) + u*noise(a+1)) + v*((1-u)*noise(a+137) + u*noise(a+138));
    }

    private static int lava(double heat, double opacity) {
        int red = (int)(43 + 212*sat((heat-.14)*2.6));
        int green = (int)(8 + 189*sat((heat-.5)*2.04));
        int blue = (int)(14 + 93*sat((heat-.9)*7));
        return alpha(red << 16 | green << 8 | blue, opacity);
    }

    // Wide banks below the flight deck twist into two tapered, rolling streams at the sill.
    private void smoke() {
        // Only the opening stroke accelerates the current. Hover time must not amplify that stroke.
        for (int side : new int[]{-1,1}) {
            for (int j = 0; j < 3; j++) {
                for (int i = 0; i < 36; i++) {
                    double u = (i/36. + .064*t + .21*p + j*.21 + side*.06 + 1) % 1;
                    double turn = 7*u + j*1.37 + 1.25*t + side*.78;
                    double lift = p * u*u;
                    double span = (1 - u)*28 + 4;
                    double x = side * (span + (6 - 4*u)*cos(turn) + 3*sin(4*u) + 2*sin(i*34.));
                    double y = -26 + 4.6*sin(turn) + lift*13 - 4*j*(1-u) + 2*sin(i*17.);
                    double z = -54*(1-u) - 4 + 3*sin(turn + .6);
                    double scale = (1 - lift*.47) * (4.5 + 5*noise(i+41*j));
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
