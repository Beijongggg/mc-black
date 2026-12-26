package dev.beijong.mcblack;

import net.minecraft.core.BlockPos;

/** The opening is in the XY plane. The route is named for its destination. */
enum GateRoute {
    NETHER("地狱门", 145, 700),
    END("末地门", 75, 550);

    final BlockPos center;
    private final String name;

    GateRoute(String name, int y, int z) {
        this.name = name;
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
}
