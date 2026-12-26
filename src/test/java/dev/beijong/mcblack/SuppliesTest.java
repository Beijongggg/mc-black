package dev.beijong.mcblack;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SuppliesTest {
    @Test void theTwoOptionalStopsAdvanceIndependentlyOfTheGateAndOfWhichCratesWereOpened() {
        var flight = new Flight();
        assertTrue(Supplies.markers(flight).contains("货场190"));
        assertTrue(Supplies.markers(flight).contains("货场420"));
        flight.align(.5, 240.5, 0);
        assertTrue(Supplies.markers(flight).contains("货场180"));
        assertTrue(Supplies.markers(flight).contains("残楼296"));
        assertEquals(0, flight.bearing(.5, 700.5));
        flight.align(.5, 680.5, 0);
        assertTrue(Supplies.markers(flight).isEmpty());
    }
}
