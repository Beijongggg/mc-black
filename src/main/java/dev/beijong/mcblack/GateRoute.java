package dev.beijong.mcblack;

import java.util.Set;
import net.minecraft.core.BlockPos;

/** The opening is in the XY plane. The route is named for its destination. */
enum GateRoute {
    NETHER("地狱门", 145, 700, new Flight.Point(.5, 75, .5)),
    END("末地门", 75, 550, new Flight.Point(.5, 100, -111.5));

    final BlockPos center;
    final Flight.Point exit;
    private final String name;

    GateRoute(String name, int y, int z, Flight.Point exit) {
        this.name = name;
        this.exit = exit;
        center = new BlockPos(0, y, z);
    }

    double distance(Flight.Point p) {
        return Math.sqrt(center.distToCenterSqr(p.x(), p.y(), p.z()));
    }

    String hud(Flight flight, String phase) {
        int altitude = (int) Math.round(center.getY() - flight.position().y());
        String height = Math.abs(altitude) < 3 ? "" : (altitude > 0 ? " 升" : " 降") + Math.abs(altitude);
        String target = name + " " + Math.round(distance(flight.position())) + "m" + height;
        return Instruments.hud(flight.fuelPercent(), flight.aboard(),
                flight.bearing(center.getX() + .5, center.getZ() + .5), target + " " + phase);
    }

    boolean enter(Flight flight, Flight.Point previous, Set<BlockPos> blocks,
                  boolean open, boolean advancing) {
        double plane = center.getZ() + .5;
        if (previous.z() >= plane || flight.position().z() < plane) return false;
        double cx = center.getX() + .5, cy = center.getY() + .5;
        var p = flight.position();
        if (Math.abs(p.x() - cx) > 17.5 || Math.abs(p.y() - cy) > 14.5) return false;
        var hull = new Clearance(p, flight.rotation(), blocks).bounds;
        double x = Math.max(cx - hull.minX, hull.maxX - cx);
        double y = Math.max(cy - hull.minY, hull.maxY - cy);
        boolean fits = this == NETHER ? x <= 17.5 && y <= 14.5 : Math.hypot(x, y) < 16.25;
        if (fits && open && advancing && flight.airborne() && flight.pilot() != null && flight.aboard() == 7) {
            flight.relocate(exit);
            return true;
        }
        flight.holdAt(previous);
        return false;
    }
}
