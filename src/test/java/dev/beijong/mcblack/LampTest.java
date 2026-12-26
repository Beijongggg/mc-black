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

    @Test void swivelFollowsTheCopilotsWorldAimAndTheLampStaysOnItsRealRightHandMount() {
        assertTrue(Airframe.parts().contains(new Airframe.Part("redstone_lamp", -2, 1, 3)));
        flight.board(copilot, Flight.Role.COPILOT);
        assertNull(flight.beam(0, -1, 0));
        flight.lamp(copilot, true);
        var beam = flight.beam(0, -14, -2);
        assertTrue(beam.contains(-2.5, 146, .5), "梯脚");
        assertFalse(beam.contains(-12.5, 146, 11.5), "街角");
        var corner = flight.beam(-10, -14, 9);
        assertTrue(corner.contains(-12.5, 146, 11.5));
        assertFalse(corner.contains(-2.5, 146, .5));
        assertEquals(0, flight.yaw());
        flight.align(10, 15, 90);
        var afterTurn = flight.beam(-1, 0, 0);
        assertEquals(12.5, afterTurn.z(), .05);
        assertEquals(7, afterTurn.x(), .05);
        assertTrue(afterTurn.contains(-5, 161, 12));
    }

    @Test void crewCanDistinguishAnInjuredPersonInTheLightFromOneInClosingFog() {
        var survivor = new Exposure();
        for (int i=0; i<59; i++) survivor.step(true, false);
        assertEquals("", survivor.warning("Crew6", false));
        survivor.step(true, false);
        assertEquals(" §c急撤 Crew6", survivor.warning("Crew6", false));
        survivor.step(true, true);
        assertEquals(" §e灯下急撤 Crew6", survivor.warning("Crew6", true));
        survivor.step(true, false);
        assertEquals(" §6回雾急撤 Crew6", survivor.warning("Crew6", false));
        for (int i=1; i<40; i++) survivor.step(true, false);
        assertEquals(" §c急撤 Crew6", survivor.warning("Crew6", false));
        survivor.step(false, false);
        assertEquals("", survivor.warning("Crew6", false));
    }
}
