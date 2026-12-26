package dev.beijong.mcblack;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;

/** Progress belongs to the aircraft's route, independently of its crew or the inventory. */
final class EndGate {
    private static final Set<BlockPos> SOCKETS = GateScene.SOCKETS.stream()
            .map(c -> GateRoute.END.center.offset(c.x(), c.y(), c.z())).collect(Collectors.toUnmodifiableSet());
    private final List<BlockPos> filled = new ArrayList<>();

    static boolean socket(BlockPos pos) { return SOCKETS.contains(pos); }

    List<BlockPos> lit() { return List.copyOf(filled); }

    boolean install(BlockPos socket) {
        return socket(socket) && !filled.contains(socket) && filled.add(socket.immutable());
    }

    int pearls() { return filled.size(); }
    boolean open() { return pearls() == SOCKETS.size(); }
}
