package dev.beijong.mcblack;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

/** Broad phase over the real assembly, then a horizontal separating-axis test per occupied cell. */
final class Clearance {
    private final Flight.Point deck;
    private final Set<BlockPos> blocks;
    private final double sin, cos, half;
    private final double rotorRadius;
    final AABB bounds;

    Clearance(Flight.Point deck, double yaw, Set<BlockPos> blocks) {
        this.deck = deck;
        this.blocks = blocks;
        sin = Math.sin(Math.toRadians(yaw));
        cos = Math.cos(Math.toRadians(yaw));
        half = (Math.abs(sin) + Math.abs(cos)) * 0.5;
        double arm = 0, rx = 0, rz = 0;
        int bottom = 0, top = 0;
        for (BlockPos b : blocks) {
            int x = b.getX(), z = b.getZ();
            bottom = Math.min(bottom, b.getY());
            top = Math.max(top, b.getY() + 1);
            if (b.getY() == Assembly.HUB.getY()) {
                arm = Math.max(arm, Math.hypot(Math.abs(x) + 0.5, Math.abs(z) + 0.5));
            } else {
                rx = Math.max(rx, Math.abs(x * cos - z * sin) + half);
                rz = Math.max(rz, Math.abs(x * sin + z * cos) + half);
            }
        }
        rotorRadius = arm;
        rx = Math.max(rx, arm);
        rz = Math.max(rz, arm);
        bounds = new AABB(deck.x() - rx, deck.y() + bottom, deck.z() - rz,
                          deck.x() + rx, deck.y() + top, deck.z() + rz);
    }

    boolean hits(AABB obstacle) {
        if (!bounds.intersects(obstacle)) return false;
        double ox = (obstacle.maxX + obstacle.minX) / 2 - deck.x();
        double oz = (obstacle.maxZ + obstacle.minZ) / 2 - deck.z();
        double ex = (obstacle.maxX - obstacle.minX) / 2;
        double ez = (obstacle.maxZ - obstacle.minZ) / 2;
        double hubY = deck.y() + Assembly.HUB.getY();
        if (obstacle.maxY > hubY && obstacle.minY < hubY + 1
                && Math.hypot(Math.max(0, Math.abs(ox) - ex), Math.max(0, Math.abs(oz) - ez)) < rotorRadius)
            return true;
        for (BlockPos block : blocks) {
            double y = deck.y() + block.getY();
            if (y == hubY || obstacle.maxY <= y || obstacle.minY >= y + 1) continue;
            double dx = ox - (block.getX() * cos - block.getZ() * sin);
            double dz = oz - (block.getX() * sin + block.getZ() * cos);
            if (Math.abs(dx) >= ex + half - 1e-7 || Math.abs(dz) >= ez + half - 1e-7) continue;
            if (Math.abs(dx * cos + dz * sin) < 0.5 + ex * Math.abs(cos) + ez * Math.abs(sin) - 1e-7
                    && Math.abs(dz * cos - dx * sin) < 0.5 + ex * Math.abs(sin) + ez * Math.abs(cos) - 1e-7)
                return true;
        }
        return false;
    }
}
