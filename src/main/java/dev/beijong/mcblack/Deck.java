package dev.beijong.mcblack;

import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Flight coordinates use the centre of each floor tile. Minecraft block hits use its corner. */
final class Deck {
    private static final List<AABB> CUBE = List.of(new AABB(0, 0, 0, 1, 1, 1));

    static BlockHitResult aim(Vec3 eye, Vec3 direction, double range, Set<BlockPos> parts) {
        Vec3 start = eye.add(.5, 0, .5);
        Vec3 end = start.add(direction.scale(range));
        BlockHitResult nearest = null;
        for (var pos : parts) {
            if (pos.getY() >= 4) continue;
            var hit = AABB.clip(CUBE, start, end, pos);
            if (hit != null) {
                nearest = hit;
                end = hit.getLocation();
            }
        }
        return nearest;
    }
}
