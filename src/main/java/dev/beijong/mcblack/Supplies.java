package dev.beijong.mcblack;

import java.util.List;
import net.minecraft.core.BlockPos;

final class Supplies {
    private record Stop(SupplySite.Kind kind, BlockPos ground) {}
    private static final List<Stop> ROUTE = List.of(
            new Stop(SupplySite.Kind.YARD, new YardQuake(false).center()),
            new Stop(SupplySite.Kind.YARD, new YardQuake(true).center()),
            new Stop(SupplySite.Kind.ROOF, new BlockPos(-19, 154, 535)));

    static String markers(Flight flight) {
        var position = flight.position();
        var display = new StringBuilder();
        int count = 0;
        for (var stop : ROUTE) {
            double x = stop.ground.getX() + .5, z = stop.ground.getZ() + .5;
            if (position.z() > z + 25) continue;
            long distance = Math.round(Math.hypot(position.x() - x, position.z() - z));
            double angle = flight.bearing(x, z);
            char arrow = "↑↗→↘↓↙←↖".charAt(Math.floorMod(Math.round(angle / 45), 8));
            display.append(" §6").append(arrow).append(stop.kind == SupplySite.Kind.YARD ? "货场" : "残楼")
                    .append(distance).append('m');
            if (++count == 2) break;
        }
        return display.toString();
    }
}
