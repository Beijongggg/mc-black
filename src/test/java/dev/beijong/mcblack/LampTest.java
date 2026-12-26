package dev.beijong.mcblack;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LampTest {
    private final Flight flight = new Flight();
    private final UUID pilot = UUID.randomUUID(), copilot = UUID.randomUUID();
    private final Flight.Controls hover = new Flight.Controls(0, 0, false, false, 0);
    private final Flight.Airspace field = new FlightTest.FlatField(160);

    @Test void onlyTheCopilotCanLeanOutAndLightTheLadderAndHandingOverSwitchesItOff() {
        flight.board(pilot, Flight.Role.PILOT);
        flight.board(copilot, Flight.Role.COPILOT);
        var pilotSeat = flight.passenger(pilot);
        var seat = flight.passenger(copilot);
        assertFalse(flight.lamp(pilot, true));
        assertFalse(flight.lampOn());
        assertTrue(flight.lamp(copilot, true));
        assertEquals(flight.world(-2.7, 0, 2), flight.passenger(copilot));
        assertEquals(pilotSeat, flight.passenger(pilot));
        assertTrue(flight.lamp(copilot, false));
        assertEquals(seat, flight.passenger(copilot));
        assertTrue(flight.lamp(copilot, true));
        assertTrue(flight.board(copilot, Flight.Role.CABIN));
        assertFalse(flight.lampOn());
        assertTrue(flight.board(copilot, Flight.Role.COPILOT));
        assertEquals(seat, flight.passenger(copilot));
    }

    @Test void lightingAddsThirtyPercentAtIdleAndHoverAndStopsOnEmpty() {
        flight.board(pilot, Flight.Role.PILOT);
        flight.board(copilot, Flight.Role.COPILOT);
        assertEquals(200, second(false));
        assertEquals(260, second(true));
        for (int i=0; i<60; i++) flight.tick(pilot, new Flight.Controls(0, 0, true, false, 0), field);
        assertTrue(flight.airborne());
        var position = flight.position();
        assertEquals(800, second(false));
        assertEquals(1040, second(true));
        assertEquals(position, flight.position());
        for (int i=0; i<2000; i++) flight.tick(pilot, hover, field);
        assertEquals(0, flight.fuelHeat());
        assertFalse(flight.lampOn());
        assertFalse(flight.lamp(copilot, true));
        assertTrue(flight.refuel(300));
        assertFalse(flight.lampOn());
    }

    private int second(boolean lit) {
        assertTrue(flight.lamp(copilot, lit));
        int before = flight.fuelHeat();
        for (int i=0; i<20; i++) flight.tick(pilot, hover, field);
        return before - flight.fuelHeat();
    }
}
