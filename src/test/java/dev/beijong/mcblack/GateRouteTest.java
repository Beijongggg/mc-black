package dev.beijong.mcblack;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class GateRouteTest {
    final Flight flight = new Flight();
    final UUID pilot = UUID.randomUUID();

    @Test void hudNavigatesToTheCorrectGateAndShowsOneMissingCrewmate() {
        flight.board(pilot, Flight.Role.PILOT);
        for (int i = 0; i < 5; i++) flight.board(UUID.randomUUID(), Flight.Role.CABIN);
        flight.align(.5, 620.5, 0);
        var approach = GateRoute.NETHER.hud(flight, "飞行");
        assertTrue(approach.contains("↑") && approach.contains("地狱门") && approach.contains("还差1人"), approach);
        var next = GateRoute.END.hud(flight, "飞行");
        assertTrue(next.contains("↓") && next.contains("末地门") && next.contains("6/7"), next);
    }
}
