package dev.beijong.mcblack;

import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.UUID;

import static dev.beijong.mcblack.Flight.Role.*;
import static org.junit.jupiter.api.Assertions.*;

class FlightTest {
    final Flight flight = new Flight();
    final UUID pilot = UUID.randomUUID(), copilot = UUID.randomUUID();

    @Test void sevenDifferentPlacesAndNoEighthOrSecondPilot() {
        assertTrue(flight.board(pilot, PILOT));
        assertFalse(flight.board(copilot, PILOT));
        assertTrue(flight.board(copilot, COPILOT));
        for (int i = 0; i < 5; i++) assertTrue(flight.board(UUID.randomUUID(), CABIN));
        assertFalse(flight.board(UUID.randomUUID(), CABIN));
        assertEquals(7, flight.aboard());
        assertEquals(7, new HashSet<>(flight.crew().values()).size());
        assertEquals(pilot, flight.pilot());
        assertEquals(copilot, flight.copilot());
        assertEquals(new Flight.Point(1.5, 160, 2.5), flight.passenger(pilot));
        assertTrue(flight.fuelPercent() > 0);
    }

    record FlatField(double deckHeight) implements Flight.Airspace {
        public boolean clear(Flight.Point p) { return p.y() >= deckHeight; }
        public boolean supported(Flight.Point p) { return p.y() == deckHeight; }
    }

    final Flight.Controls start = new Flight.Controls(0, 0, true, false, 0);
    final Flight.Controls hover = new Flight.Controls(0, 0, false, false, 0);
    final Flight.Controls down = new Flight.Controls(0, 0, false, true, 0);

    void tick(int ticks, Flight.Controls input) {
        for (int i = 0; i < ticks; i++) flight.tick(pilot, input, new FlatField(160));
    }

    @Test void onlyThePilotCanSignalAndAbortBeforeLiftoff() {
        flight.board(pilot, PILOT);
        flight.board(copilot, COPILOT);
        flight.tick(copilot, start, new FlatField(160));
        assertTrue(flight.landed());
        double idle = flight.rotor();
        tick(1, start);
        assertTrue(flight.signal());
        tick(58, hover);
        assertTrue(flight.rotor() > idle);
        assertFalse(flight.signal());
        assertEquals(160, flight.position().y());
        tick(1, down);
        tick(60, hover);
        assertTrue(flight.landed());
        assertEquals(160, flight.position().y());
        assertEquals(idle, flight.rotor());
    }

    @Test void sevenLiftTogetherButLeavingTwoBehindDoesNotPullThemBackIn() {
        flight.board(pilot, PILOT);
        for (int i = 0; i < 6; i++) flight.board(UUID.randomUUID(), CABIN);
        tick(1, start);
        tick(59, hover);
        assertTrue(flight.position().y() > 160);
        for (UUID id : flight.crew().keySet()) assertEquals(flight.position().y(), flight.passenger(id).y());

        tick(40, down);
        assertTrue(flight.landed());
        assertEquals(160, flight.position().y());
        var outside = flight.crew().keySet().stream().skip(1).limit(2).toList();
        outside.forEach(flight::remove);
        tick(80, start);
        assertTrue(flight.position().y() > 163);
        assertEquals(5, flight.aboard());
        for (UUID id : outside) assertFalse(flight.crew().containsKey(id));
    }

    @Test void cruiseStrafeHoverHandOverThenLandInAField() {
        flight.board(pilot, PILOT);
        flight.board(copilot, COPILOT);
        tick(80, start);
        double altitude = flight.position().y();
        tick(40, new Flight.Controls(1, 0, false, false, 0));
        assertTrue(flight.position().z() > 20);
        tick(40, new Flight.Controls(0, 1, false, false, 0));
        assertTrue(flight.position().x() > 10);
        tick(20, hover);
        var stopped = flight.position();
        tick(20, hover);
        assertEquals(stopped, flight.position());
        assertEquals(altitude, stopped.y());
        assertTrue(flight.board(pilot, CABIN));
        assertTrue(flight.board(copilot, PILOT));
        tick(20, down);
        assertEquals(stopped, flight.position());
        for (int i = 0; i < 500; i++) flight.tick(copilot, down, new FlatField(79));
        assertTrue(flight.landed());
        assertEquals(79, flight.position().y());
    }

    @Test void turnWestTogetherAndGiveThePilotACorrectPointer() {
        flight.board(pilot, PILOT);
        flight.board(copilot, COPILOT);
        tick(70, start);
        tick(45, new Flight.Controls(0, 0, false, false, 90));
        assertEquals(90, flight.yaw());
        assertEquals(-90, flight.bearing(0.5, 700), 0.01);
        assertEquals(-1.5, flight.passenger(pilot).x(), 0.001);
        assertEquals(1.5, flight.passenger(pilot).z(), 0.001);
        assertEquals(-1.5, flight.passenger(copilot).z(), 0.001);
        tick(40, new Flight.Controls(1, 0, false, false, 90));
        assertTrue(flight.position().x() < -19);
        assertEquals(0.5, flight.position().z(), 0.001);
    }

    @Test void cannotFlyThroughAWallOrIdleOverAnUnsupportedSlope() {
        flight.board(pilot, PILOT);
        tick(80, start);
        Flight.Airspace ravine = new Flight.Airspace() {
            public boolean clear(Flight.Point p) { return p.z() < 8 && p.y() >= 161; }
            public boolean supported(Flight.Point p) { return false; }
        };
        for (int i = 0; i < 40; i++) {
            flight.tick(pilot, new Flight.Controls(1, 0, false, false, 0), ravine);
        }
        assertTrue(flight.position().z() >= 7 && flight.position().z() < 8);
        for (int i = 0; i < 40; i++) flight.tick(pilot, down, ravine);
        assertTrue(flight.airborne());
        assertTrue(flight.position().y() >= 161);
    }

    @Test void boardingRequiresAReachableCabinAndATakeoffDoesNotRecallStragglers() {
        assertTrue(flight.canBoard(new Flight.Point(-4, 159, 0.5)));
        assertFalse(flight.canBoard(new Flight.Point(-14, 159, 0.5)));
        flight.board(pilot, PILOT);
        tick(62, start);
        assertFalse(flight.canBoard(new Flight.Point(-4, 159, 0.5)));
    }
}
