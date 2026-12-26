package dev.beijong.mcblack;

/** World coordinates shared by the exposure rule, rendering and the flight rehearsal. */
public record BlackTide(long tick, double frontZ, double crestY) {
    public double height(double x, double z) {
        double t = tick * .05;
        double surge = Math.sin(.38 * z - 1.6 * t + Math.sin(.31 * x));
        double curl = Math.sin(.63 * x + .47 * z - 2.2 * t + surge);
        double edge = z - frontZ - 1.8 * Math.sin(.23 * x - t * .56);
        return crestY + .95 * surge + .65 * curl - 2.5 * Math.max(0, edge);
    }

    public record Hit(double x, double y, double z) {}

    @FunctionalInterface
    public interface Scene {
        /** The nearest blocking face between the lamp and the point, or null in open air. */
        Hit trace(Beam lamp, double x, double y, double z);
    }

    /** Both upright and oblique beams are measured perpendicular to the lamp's axis. */
    public record Beam(double x, double y, double z, double dx, double dy, double dz) {
        /** Local X while operating the lamp. The deck ends at -2.5 and masks a vertical view. */
        public static final double LEAN_X = -2.70;

        static final int RANGE = 64;

        public Beam {
            double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (!(length > 0) || !Double.isFinite(length)) throw new IllegalArgumentException("Invalid lamp direction");
            dx /= length;
            dy /= length;
            dz /= length;
        }

        static double radius(double distance) {
            return 1.25 + .23 * distance;
        }

        public boolean contains(double px, double py, double pz) {
            return radial(px, py, pz) <= 1;
        }

        public boolean lit(Scene scene, double px, double py, double pz) {
            return contains(px, py, pz) && scene.trace(this, px, py, pz) == null;
        }

        double radial(double px, double py, double pz) {
            double a = px - x, b = py - y, c = pz - z;
            double d = a * dx + b * dy + c * dz;
            if (d < 0 || d > RANGE) return Double.POSITIVE_INFINITY;
            return Math.sqrt(Math.max(0, a*a + b*b + c*c - d*d)) / radius(d);
        }
    }
}
