package dev.beijong.mcblack;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;

final class Horde {
    private static final int LIMIT = 32;

    /** Feet at the rear of the ridge, behind the shop, on the road and by the warehouse. */
    static List<BlockPos> arrivals(BlackTide tide, BlockPos yard, int deployed) {
        if (deployed >= LIMIT || tide.tick() % 10 != 0) return List.of();
        int lane = (int) (tide.tick() / 10 % 5);
        var result = new ArrayList<BlockPos>(4);
        for (var feet : List.of(yard.offset(lane * 2 - 4, 1, -28), yard.offset(-15 + lane, 1, 16),
                yard.offset(6, 1, 11 + lane), yard.offset(-15, 1, -6 - lane))) {
            if (tide.height(feet.getX() + .5, feet.getZ() + .5) > feet.getY() + .5)
                result.add(feet);
            if (deployed + result.size() == LIMIT) break;
        }
        return result;
    }
}
