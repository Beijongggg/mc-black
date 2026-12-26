package dev.beijong.mcblack;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class EndGateTest {
    @Test void theActualClickedSocketLightsAndAnAlreadyLitOneCostsNothing() {
        var ring = new EndGate();
        var right = new BlockPos(3, 60, 547);
        assertTrue(ring.install(right));
        assertEquals(java.util.List.of(right), ring.lit());
        assertFalse(ring.install(right));
        assertEquals(java.util.List.of(right), ring.lit());
    }

    @Test void theNavigatorCanDistinguishLandingAndRopeSitesFromTheGate() {
        var flight = new Flight();
        flight.relocate(GateRoute.NETHER.exit);
        var hud = Supplies.netherMarkers(flight);
        assertTrue(hud.contains("宽台145m") && hud.contains("窄台300m"), hud);
        flight.relocate(new Flight.Point(.5, 75, 392.5));
        var reserve = Supplies.netherMarkers(flight);
        assertTrue(reserve.contains("宽台73m") && !reserve.contains("窄台"), reserve);
    }

    @Test void onlyThreeDistinctSocketsOpenTheRingInAnyOrder() {
        var ring = new EndGate();
        assertFalse(ring.open());
        assertFalse(ring.install(new BlockPos(1, 60, 547)));
        assertTrue(ring.install(new BlockPos(3, 60, 547)));
        assertFalse(ring.install(new BlockPos(3, 60, 547)));
        assertTrue(ring.install(new BlockPos(-3, 60, 547)));
        assertEquals(2, ring.pearls());
        assertFalse(ring.open());
        assertTrue(ring.install(new BlockPos(0, 60, 547)));
        assertTrue(ring.open());
    }
}
