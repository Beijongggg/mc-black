package dev.beijong.mcblack;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import java.util.Set;
import java.util.Map;
import net.minecraft.core.BlockPos;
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

    final Flight.Airspace sky = new FlightTest.FlatField(0);

    void approach() {
        flight.board(pilot, Flight.Role.PILOT);
        for (int i = 0; i < 5; i++) flight.board(UUID.randomUUID(), Flight.Role.CABIN);
        flight.align(.5, 690.5, 0);
        for (int i = 0; i < 60; i++) flight.tick(pilot, new Flight.Controls(0, 0, true, false, 0), sky);
        for (int i = 0; i < 61; i++) flight.tick(pilot, new Flight.Controls(0, 0, false, true, 0), sky);
    }

    boolean flyIntoGate(boolean open) {
        for (int i = 0; i < 36; i++) {
            var previous = flight.position();
            flight.tick(pilot, new Flight.Controls(1, 0, false, false, 0), sky);
            if (GateRoute.NETHER.enter(flight, previous, Set.of(Assembly.HUB.east(7)), open, true))
                return true;
        }
        return false;
    }

    @Test void sixStayOnApproachWithoutPullingInTheSeventh() {
        approach();
        var occupants = Map.copyOf(flight.crew());
        assertFalse(flyIntoGate(true));
        assertTrue(flight.position().z() > 699 && flight.position().z() < 700.5, flight.position().toString());
        assertEquals(occupants, flight.crew());
    }

    @Test void sevenExitStillFlyingWithSameLocalPositionsHeadingAndMomentum() {
        approach();
        flight.board(UUID.randomUUID(), Flight.Role.CABIN);
        flight.align(1.5, 690.5, 4);
        var occupants = Map.copyOf(flight.crew());
        var input = new Flight.Controls(1, 0, false, false, 4);
        boolean crossed = false;
        for (int i = 0; i < 36 && !crossed; i++) {
            var previous = flight.position();
            flight.tick(pilot, input, sky);
            crossed = GateRoute.NETHER.enter(flight, previous,
                    Set.of(Assembly.HUB.east(7), new BlockPos(-10, -1, 0)), true, true);
        }
        assertTrue(crossed);
        assertEquals(new Flight.Point(.5, 75, .5), flight.position());
        assertEquals(occupants, flight.crew());
        assertEquals(4, flight.yaw());
        assertTrue(flight.airborne());
        flight.tick(pilot, new Flight.Controls(0, 0, false, false, 4), sky);
        assertTrue(flight.position().z() > 1, "must keep forward momentum after releasing W");
    }

    @Test void aClosedGateOrDriftCannotTakeSevenAcross() {
        approach();
        flight.board(UUID.randomUUID(), Flight.Role.CABIN);
        assertFalse(flyIntoGate(false));
        flight.align(.5, 700.49, 0);
        var previous = flight.position();
        flight.tick(pilot, new Flight.Controls(1, 0, false, false, 0), sky);
        assertFalse(GateRoute.NETHER.enter(flight, previous, Set.of(Assembly.HUB), true, false));
        assertTrue(flight.position().z() < 700.5);
    }

    @Test void flyingPastTheFrameDoesNotTriggerItAndTheRotorMustFit() {
        approach();
        flight.board(UUID.randomUUID(), Flight.Role.CABIN);
        flight.align(35, 690.5, 0);
        assertFalse(flyIntoGate(true));
        assertTrue(flight.position().z() > 700.5);
        flight.align(12, 690.5, 0);
        assertFalse(flyIntoGate(true));
        assertTrue(flight.position().z() < 700.5);
    }
}
