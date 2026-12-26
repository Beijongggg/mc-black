package dev.beijong.mcblack;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FuelTest {
    private final Flight flight = new Flight();
    private final UUID pilot = UUID.randomUUID();
    private final Flight.Controls up = new Flight.Controls(0, 0, true, false, 0);
    private final Flight.Controls hover = new Flight.Controls(0, 0, false, false, 0);
    private final Flight.Airspace field = new FlightTest.FlatField(160);

    private void run(int ticks, Flight.Controls input, boolean lamp) {
        for (int i = 0; i < ticks; i++) flight.tick(pilot, input, field, lamp);
    }

    @Test void fortySecondsOnGroundCostTenSecondsHoveringWithAndWithoutLamp() {
        int start = flight.fuelHeat();
        run(800, hover, false);
        assertEquals(8000, start - flight.fuelHeat());
        run(800, hover, true);
        assertEquals(18400, start - flight.fuelHeat());
        flight.board(pilot, Flight.Role.PILOT);
        run(60, up, false);
        int flying = flight.fuelHeat();
        run(200, hover, false);
        assertEquals(8000, flying - flight.fuelHeat());
        run(200, hover, true);
        assertEquals(18400, flying - flight.fuelHeat());
    }

    @Test void coalLastsLongerThanLumberAndFullTankRefusesAnotherItem() {
        int start = flight.fuelHeat();
        assertFalse(flight.refuel(0));
        assertTrue(flight.refuel(300));
        assertEquals(3000, flight.fuelHeat() - start);
        assertTrue(flight.refuel(1600));
        assertEquals(19000, flight.fuelHeat() - start);
        assertTrue(flight.refuel(20000));
        assertEquals(100, flight.fuelPercent());
        assertFalse(flight.refuel(300));
    }

    @Test void lowFuelSignalSoundsOnlyWhenCrossingTwentyPercent() {
        flight.board(pilot, Flight.Role.PILOT);
        run(1199, up, false);
        assertEquals(21, flight.fuelPercent());
        assertFalse(flight.lowFuelSignal());
        run(1, hover, false);
        assertEquals(20, flight.fuelPercent());
        assertTrue(flight.lowFuelSignal());
        run(1, hover, false);
        assertFalse(flight.lowFuelSignal());
        flight.refuel(100);
        run(24, hover, false);
        assertTrue(flight.lowFuelSignal());
    }

    @Test void oneSalvagedPlankArrestsTheDescentAndLetsTheSamePilotClimb() {
        flight.board(pilot, Flight.Role.PILOT);
        run(100, up, false);
        run(2300, hover, false);
        assertEquals(0, flight.fuelPercent());
        double altitude = flight.position().y(), rotor = flight.rotor();
        run(40, up, false);
        assertTrue(flight.airborne());
        assertTrue(flight.rotor() < rotor);
        assertTrue(flight.position().y() < altitude);
        double rescue = flight.position().y();
        assertTrue(flight.refuel(300));
        run(10, up, false);
        assertTrue(flight.position().y() > rescue);
        assertEquals(pilot, flight.pilot());
    }

    @Test void forcedLandingStopsAndMustBeRefuelledToRestart() {
        flight.board(pilot, Flight.Role.PILOT);
        run(61, up, false);
        run(2500, hover, false);
        run(90, up, false);
        assertTrue(flight.landed());
        assertEquals(160, flight.position().y());
        assertEquals(0, flight.rotor());
        flight.restart(30);
        assertTrue(flight.landed());
        assertEquals(10, flight.fuelPercent());
        run(60, up, false);
        assertTrue(flight.airborne());
    }
}
