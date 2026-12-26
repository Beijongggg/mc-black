package dev.beijong.mcblack;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class EndGateTest {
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
