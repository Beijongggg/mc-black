package dev.beijong.mcblack;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SuppliesTest {
    @Test void diversionAfterLootingTheFirstStopUsesTheRightChestForEachSite() {
        var roof = Supplies.route(false).getLast();
        assertEquals(new BlockPos(-19, 155, 538), roof.chest());
        var narrow = Supplies.route(true).get(1);
        assertEquals(new BlockPos(-3, 60, 303), narrow.chest());
        assertEquals(312, narrow.farEdge());
        assertEquals(new BlockPos(-11, 59, 465), Supplies.route(true).getLast().chest());
    }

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
