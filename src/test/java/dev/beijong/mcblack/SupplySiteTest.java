package dev.beijong.mcblack;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static dev.beijong.mcblack.SupplySite.Kind.*;

class SupplySiteTest {
    private record Cell(int x, int y, int z) {}
    private final Map<Cell, String> scene = new HashMap<>();

    private void place(int x, int y, int z, String block) {
        var cell = new Cell(x, y, z);
        if (block.equals("air")) scene.remove(cell);
        else scene.put(cell, block);
    }

    private String at(int x, int y, int z) {
        return scene.get(new Cell(x, y, z));
    }

    @Test void openSitesHaveRotorTailAndSkidClearanceAndRoomForTwoReturningPlayers() {
        for (var kind : new SupplySite.Kind[]{YARD, WIDE}) {
            scene.clear();
            SupplySite.build(this::place, kind);
            for (int x = -8; x <= 8; x++) for (int z = -11; z <= 8; z++) {
                if ((x*x+z*z > 72) && Math.abs(x) > 3) continue;
                assertNotNull(at(x,0,z));
                for (int y = 1; y <= 12; y++) assertNull(at(x,y,z));
            }
            assertEquals("chest", at(-11,1,0));
            assertNull(at(-11,2,0));
            for (int x = -10; x <= -3; x++) for (int z = -1; z <= 1; z++) {
                assertNotNull(at(x,0,z));
                assertNull(at(x,1,z));
                assertNull(at(x,2,z));
            }
            assertTrue(scene.containsValue("orange_concrete"));
        }
    }

    @Test void ladderSitesExposeTheEdgesAndKeepAReturnLaneToTheRope() {
        for (var kind : new SupplySite.Kind[]{ROOF, NARROW}) {
            scene.clear();
            SupplySite.build(this::place, kind);
            assertEquals("chest", at(0,1,3));
            assertNull(at(0,2,3));
            for (int z = -2; z < 3; z++) {
                assertNull(at(-2,0,z));
                assertNull(at(2,0,z));
                for (int x = -1; x <= 1; x++) {
                    assertNotNull(at(x,0,z));
                    for (int y = 1; y <= 10; y++) assertNull(at(x,y,z));
                }
            }
            assertTrue(scene.containsValue("orange_concrete"));
        }
    }
}
