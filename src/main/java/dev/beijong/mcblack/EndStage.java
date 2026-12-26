package dev.beijong.mcblack;

import net.minecraft.core.BlockPos;

final class EndStage {
    static final BlockPos PAD = new BlockPos(0, 78, -90);

    static String hud(Flight flight, String phase, boolean defeated) {
        var p = flight.position();
        boolean preparing = !defeated && p.z() < PAD.getZ() + 20;
        double z = preparing ? PAD.getZ() + .5 : .5;
        long distance = Math.round(Math.hypot(p.x() - .5, p.z() - z));
        String goal = defeated ? "中央返回门" : preparing ? "整备台" : "末影龙 · 主岛";
        return Instruments.hud(flight.fuelPercent(), flight.aboard(), flight.bearing(.5, z),
                goal + " " + distance + "m " + phase);
    }
}
