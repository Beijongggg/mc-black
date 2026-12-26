package dev.beijong.mcblack;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TideSeatTest {
    @Test void copilotCanSeeTheLadderFootWhenLeaningOutOfTheAssembledAirframe() {
        var aircraft = new Flight();
        var id = UUID.randomUUID();
        assertTrue(aircraft.board(id, Flight.Role.COPILOT));
        var seat = aircraft.crew().get(id);
        assertFalse(visible(seat.x(), seat.z()), "the deck blocks the ordinary seat's view");
        assertTrue(visible(BlackTide.Beam.LEAN_X, seat.z()), "the copilot must see the ladder foot");
    }

    private static boolean visible(double eyeX, double eyeZ) {
        for (int i = 0; i <= 500; i++) {
            double t = i/500.;
            double x = (1-t)*eyeX + t*(-2.6);
            double y = (1-t)*1.62 + t*(-14);
            double z = (1-t)*eyeZ;
            for (var block : Airframe.parts()) {
                if (Math.abs(block.x()-x) <= .5 && Math.abs(block.z()-z) <= .5
                        && block.y() <= y && y <= block.y()+1) return false;
            }
        }
        return true;
    }
}
