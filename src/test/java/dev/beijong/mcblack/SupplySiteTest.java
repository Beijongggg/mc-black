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

    @Test void streetTearsDownThenHousesAndTreesRiseWithoutReplacingLootedBlocks() {
        SupplySite.build(this::place, YARD);
        assertNotNull(at(11,0,0));
        for (int step = 1; step <= 8; step++) quake(false, step);
        for (int y = -11; y <= 0; y++) assertNull(at(11,y,0));
        assertNotNull(at(11,-14,0));
        assertEquals("chest", at(-11,1,0));
        assertEquals("oak_log", at(-8,1,9));
        assertEquals("bricks", at(-14,1,12));
        place(-8,1,9,"air");
        for (int step = 1; step <= 8; step++) {
            quake(true, step);
            assertEquals("bricks", at(-14,1 + step,12));
            assertEquals("oak_log", at(-8,2 + step,9));
            assertNull(at(-8,1 + step,9));
            assertNotNull(at(-8,step,9));
        }
        assertEquals("chest", at(-11,1,0));
    }

    @Test void coalAndWoodAreReachableBesideTheLandingAreaEvenWithoutChestLoot() {
        SupplySite.build(this::place, YARD);
        assertEquals("oak_log", at(-8, 1, 9));
        assertEquals("coal_ore", at(-11, 0, -4));
        assertEquals("coal_ore", at(-11, -1, -4));
        assertNotNull(at(-11, -2, -4));
        assertNull(at(-11, 1, -4));
    }

    @Test void theSideStreetContinuesPastTheCornerWithRoomForAnIncomingColumn() {
        SupplySite.build(this::place, YARD);
        for (int x = -28; x <= -14; x++) for (int z = 4; z <= 9; z++) {
            assertNotNull(at(x,0,z), "street ends at " + x + " " + z);
            assertNull(at(x,1,z));
            assertNull(at(x,2,z));
        }
    }

    private void quake(boolean rising, int step) {
        SupplySite.quake(this::place, (x,y,z) -> {
            String old = at(x,y,z);
            place(x,y+1,z, old == null ? "air" : old);
        }, rising, step);
    }
}
