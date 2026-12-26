package dev.beijong.mcblack;

import net.minecraft.core.BlockPos;

final class YardQuake {
    private final BlockPos center;
    final boolean rising;
    private int ticks;

    YardQuake(boolean rising) {
        this.rising = rising;
        center = rising ? new BlockPos(8, 139, 420) : new BlockPos(0, 124, 190);
    }

    BlockPos center() { return center; }

    /** -1 idle, 0 rumble, 1..8 successive changes to the live terrain. */
    int advance(Flight.Point aircraft) {
        if (ticks > 68) return -1;
        if (ticks == 0 && Math.hypot(aircraft.x() - center.getX(), aircraft.z() - center.getZ()) > 48)
            return -1;
        int elapsed = ticks++;
        if (elapsed == 0) return 0;
        if (elapsed < 40 || elapsed % 4 != 0) return -1;
        return 1 + (elapsed - 40) / 4;
    }
}
