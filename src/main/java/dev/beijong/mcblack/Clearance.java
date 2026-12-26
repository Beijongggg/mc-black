package dev.beijong.mcblack;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** Project the actual assembly and obstacles onto the three deck and three world axes.
 * Conservative at oblique angles. The rotor always sweeps a disc in the deck plane. */
final class Clearance {
    private final Flight.Point deck;
    private final Set<BlockPos> blocks;
    private final Quaterniond rotation;
    private final Vector3d right, up, nose, half;
    private final double rotorRadius;
    final AABB bounds;

    Clearance(Flight.Point deck, double yaw, Set<BlockPos> blocks) {
        this(deck, new Quaterniond().rotationY(Math.toRadians(-yaw)), blocks);
    }

    Clearance(Flight.Point deck, Quaterniond rotation, Set<BlockPos> blocks) {
        this.deck = deck;
        this.blocks = blocks;
        this.rotation = rotation;
        right = rotation.transform(new Vector3d(1, 0, 0));
        up = rotation.transform(new Vector3d(0, 1, 0));
        nose = rotation.transform(new Vector3d(0, 0, 1));
        half = new Vector3d((Math.abs(right.x) + Math.abs(up.x) + Math.abs(nose.x)) / 2,
                (Math.abs(right.y) + Math.abs(up.y) + Math.abs(nose.y)) / 2,
                (Math.abs(right.z) + Math.abs(up.z) + Math.abs(nose.z)) / 2);
        double arm = 0, rx = 0, rz = 0, bottom = 0, top = 0;
        var v = new Vector3d();
        for (BlockPos b : blocks) {
            if (b.getY() == Assembly.HUB.getY()) {
                arm = Math.max(arm, Math.hypot(Math.abs(b.getX()) + .5, Math.abs(b.getZ()) + .5));
            } else {
                rotation.transform(v.set(b.getX(), b.getY() + .5, b.getZ()));
                rx = Math.max(rx, Math.abs(v.x) + half.x);
                rz = Math.max(rz, Math.abs(v.z) + half.z);
                bottom = Math.min(bottom, v.y - half.y);
                top = Math.max(top, v.y + half.y);
            }
        }
        rotorRadius = arm;
        if (arm > 0) {
            double h = Assembly.HUB.getY() + 1;
            rx = Math.max(rx, arm + h * Math.abs(up.x));
            rz = Math.max(rz, arm + h * Math.abs(up.z));
            top = Math.max(top, h + arm * Math.hypot(right.y, nose.y));
        }
        bounds = new AABB(deck.x() - rx, deck.y() + bottom, deck.z() - rz,
                          deck.x() + rx, deck.y() + top, deck.z() + rz);
    }

    private static double project(Vector3d axis, double x, double y, double z) {
        return Math.abs(axis.x) * x + Math.abs(axis.y) * y + Math.abs(axis.z) * z;
    }

    boolean hits(AABB obstacle) {
        if (!bounds.intersects(obstacle)) return false;
        double ox = (obstacle.maxX + obstacle.minX) / 2 - deck.x();
        double oy = (obstacle.maxY + obstacle.minY) / 2 - deck.y();
        double oz = (obstacle.maxZ + obstacle.minZ) / 2 - deck.z();
        double ex = (obstacle.maxX - obstacle.minX) / 2;
        double ey = (obstacle.maxY - obstacle.minY) / 2;
        double ez = (obstacle.maxZ - obstacle.minZ) / 2;
        var local = rotation.transformInverse(new Vector3d(ox, oy, oz));
        double dx = project(right, ex, ey, ez), dy = project(up, ex, ey, ez), dz = project(nose, ex, ey, ez);
        if (Math.abs(local.y - Assembly.HUB.getY() - .5) < dy + .5
                && Math.hypot(Math.max(0, Math.abs(local.x) - dx), Math.max(0, Math.abs(local.z) - dz)) < rotorRadius)
            return true;
        var v = new Vector3d();
        for (var b : blocks) {
            if (b.getY() == Assembly.HUB.getY() || Math.abs(local.y - b.getY() - .5) >= dy + .5 - 1e-7
                    || Math.abs(local.x - b.getX()) >= dx + .5 - 1e-7
                    || Math.abs(local.z - b.getZ()) >= dz + .5 - 1e-7) continue;
            rotation.transform(v.set(b.getX(), b.getY() + .5, b.getZ()));
            if (Math.abs(ox - v.x) < ex + half.x - 1e-7 && Math.abs(oy - v.y) < ey + half.y - 1e-7
                    && Math.abs(oz - v.z) < ez + half.z - 1e-7) return true;
        }
        return false;
    }
}
