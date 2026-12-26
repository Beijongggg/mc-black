package preview;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Arrays;

/** Small perspective viewport for checking occlusion without loading a game client. */
final class View {
    record V(double x, double y, double z) {
        V add(V b) { return new V(x + b.x, y + b.y, z + b.z); }
        V sub(V b) { return new V(x - b.x, y - b.y, z - b.z); }
        V scale(double k) { return new V(x * k, y * k, z * k); }
        double dot(V b) { return x * b.x + y * b.y + z * b.z; }
        V cross(V b) { return new V(y * b.z - z * b.y, z * b.x - x * b.z, x * b.y - y * b.x); }
        V unit() { return scale(1 / Math.sqrt(dot(this))); }
        V rotatedY(double angle) {
            double c = Math.cos(angle), s = Math.sin(angle);
            return new V(x * c + z * s, y, z * c - x * s);
        }
        V bank(double angle) {
            double c = Math.cos(angle), s = Math.sin(angle);
            return new V(x * c - y * s, y * c + x * s, z);
        }
    }

    static final int W = 1280, H = 720;
    final BufferedImage image = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
    private final int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
    private final double[] depth = new double[W * H];
    private final byte[] frame = new byte[W * H * 3];
    private V eye, forward, right, up;
    private double focal;
    private static final int[][] FACES = {
        {0, 4, 6, 2}, {5, 1, 3, 7}, {0, 1, 5, 4},
        {2, 6, 7, 3}, {1, 0, 2, 3}, {4, 5, 7, 6}
    };
    private static final double[] LIGHT = {.88, .63, .57, 1.14, .68, .96};

    void look(V position, V target, double fovDegrees) {
        eye = position;
        forward = target.sub(eye).unit();
        right = forward.cross(new V(0, 1, 0)).unit();
        up = right.cross(forward);
        focal = H / (2 * Math.tan(Math.toRadians(fovDegrees) / 2));
        Arrays.fill(depth, 0);
        for (int y = 0; y < H; y++)
            Arrays.fill(pixels, y * W, (y + 1) * W, shade(0x9cc5ce, .55 + y * .00095));
    }

    static int shade(int rgb, double brightness) {
        int r = (int) Math.min(255, (rgb >> 16 & 255) * brightness);
        int g = (int) Math.min(255, (rgb >> 8 & 255) * brightness);
        int b = (int) Math.min(255, (rgb & 255) * brightness);
        return r << 16 | g << 8 | b;
    }

    private V camera(V p) {
        V d = p.sub(eye);
        return new V(right.dot(d), -up.dot(d), forward.dot(d));
    }

    void box(int rgb, V center, V size, double spin, double bank) {
        V[] p = new V[8];
        for (int i = 0; i < 8; i++) {
            V d = new V((i & 1) - .5, (i >> 1 & 1) - .5, (i >> 2 & 1) - .5);
            V corner = new V(d.x * size.x, d.y * size.y, d.z * size.z);
            p[i] = camera(center.add(corner.rotatedY(spin).bank(bank)));
        }
        for (int face = 0; face < FACES.length; face++) {
            int[] f = FACES[face];
            polygon(shade(rgb, LIGHT[face]), 1, p[f[0]], p[f[1]], p[f[2]], p[f[3]]);
        }
    }

    void shadow(double x, double z, double width, double length, double opacity) {
        polygon(0x101927, opacity, camera(new V(x, .02, z)), camera(new V(x + width, .02, z)),
                camera(new V(x + width, .02, z + length)), camera(new V(x, .02, z + length)));
    }

    void beam(V a, V b, V c, double opacity) {
        polygon(0xfff6c0, opacity, camera(a), camera(b), camera(c));
    }

    // Clip near aircraft surfaces before perspective division. Keep reciprocal depth for interpolation.
    private void polygon(int color, double opacity, V... vertices) {
        V[] clipped = new V[6];
        int n = 0;
        V a = vertices[vertices.length - 1];
        for (V b : vertices) {
            if ((a.z < .04) != (b.z < .04))
                clipped[n++] = a.add(b.sub(a).scale((.04 - a.z) / (b.z - a.z)));
            if (b.z >= .04) clipped[n++] = b;
            a = b;
        }
        for (int i = 0; i < n; i++) {
            V p = clipped[i];
            clipped[i] = new V(W / 2 + focal * p.x / p.z, H / 2 + focal * p.y / p.z, 1 / p.z);
        }
        for (int i = 2; i < n; i++) triangle(color, opacity, clipped[0], clipped[i - 1], clipped[i]);
    }

    private void triangle(int color, double opacity, V a, V b, V c) {
        double area = (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x);
        if (Math.abs(area) < .0001) return;
        int x0 = (int) Math.max(0, Math.min(a.x, Math.min(b.x, c.x)));
        int x1 = (int) Math.min(W - 1, Math.max(a.x, Math.max(b.x, c.x)));
        int y0 = (int) Math.max(0, Math.min(a.y, Math.min(b.y, c.y)));
        int y1 = (int) Math.min(H - 1, Math.max(a.y, Math.max(b.y, c.y)));
        double du = (c.y - a.y) / area, dv = (a.y - b.y) / area;
        for (int y = y0; y <= y1; y++) {
            double u = (x0 + .5 - a.x) * du - (y + .5 - a.y) * (c.x - a.x) / area;
            double v = (x0 + .5 - a.x) * dv + (y + .5 - a.y) * (b.x - a.x) / area;
            for (int x = x0; x <= x1; x++, u += du, v += dv) {
                if (u < 0 || v < 0 || u + v > 1) continue;
                int i = y * W + x;
                double d = a.z + u * (b.z - a.z) + v * (c.z - a.z);
                if (depth[i] >= d) continue;
                if (opacity == 1) {
                    depth[i] = d;
                    pixels[i] = color;
                } else pixels[i] = shade(pixels[i], 1 - opacity) + shade(color, opacity);
            }
        }
    }

    void write(OutputStream stream) throws IOException {
        int i = 0;
        for (int color : pixels) {
            frame[i++] = (byte) (color >> 16);
            frame[i++] = (byte) (color >> 8);
            frame[i++] = (byte) color;
        }
        stream.write(frame);
    }
}
