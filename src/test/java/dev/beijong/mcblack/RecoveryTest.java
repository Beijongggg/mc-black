package dev.beijong.mcblack;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecoveryTest {
    @Test void flyFromPadToNearestYardOnRestartFuelOnly() {
        var flight = new Flight();
        var pilot = UUID.randomUUID();
        var sky = new FlightTest.FlatField(126);
        flight.board(pilot, Flight.Role.PILOT);
        flight.align(32, 451, 92);
        flight.restart(0);
        flight.recover(new Flight.Point(.5, 160, .5), new BlockPos(0, 124, 190));
        assertEquals(0, flight.yaw());
        assertEquals(new Flight.Point(.5, 160, .5), flight.position());
        for (int i = 0; i < 60; i++) flight.tick(pilot, new Flight.Controls(0, 0, true, false, 0), sky);
        for (int i = 0; i < 292; i++) flight.tick(pilot, new Flight.Controls(1, 0, false, false, 0), sky);
        for (int i = 0; i < 150; i++) flight.tick(pilot, new Flight.Controls(0, 0, false, true, 0), sky);
        assertTrue(flight.landed());
        assertEquals(126, flight.position().y());
        assertEquals(190.5, flight.position().z(), 1);
        assertTrue(flight.fuelHeat() > 0 && flight.fuelHeat() < 5 * 800);
    }
}
