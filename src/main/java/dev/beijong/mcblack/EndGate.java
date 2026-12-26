package dev.beijong.mcblack;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;

/** Progress belongs to the aircraft's route, independently of its crew or the inventory. */
final class EndGate {
    private static final Set<BlockPos> SOCKETS = GateScene.SOCKETS.stream()
            .map(c -> GateRoute.END.center.offset(c.x(), c.y(), c.z())).collect(Collectors.toUnmodifiableSet());
    private final Set<BlockPos> filled = new HashSet<>();

    boolean install(BlockPos socket) {
        return SOCKETS.contains(socket) && filled.add(socket.immutable());
    }

    int pearls() { return filled.size(); }
    boolean open() { return pearls() == SOCKETS.size(); }
}
