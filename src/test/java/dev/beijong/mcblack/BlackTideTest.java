package dev.beijong.mcblack;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BlackTideTest {
    @Test void streetThenRoofDisappearAsTheRollingFrontReachesThem() {
        var first = new BlackTide(0, -10, 70);
        var street = new BlackTide(80, 5, 71);
        var roof = new BlackTide(160, 20, 78);
        assertTrue(first.height(0, 0) < 68);
        assertTrue(street.height(0, 0) > 68);
        assertTrue(street.height(0, 0) < 74);
        assertTrue(roof.height(0, 0) > 74);
        assertTrue(roof.height(0, 30) < 68, "there is still clear road ahead");
        assertNotEquals(roof.height(4, 0), roof.height(-4, 0), .1, "avoid a flat lid");
    }

    @Test void downwardSearchlightCoversTheLadderButNotTheOtherStreet() {
        var beam = new BlackTide.Beam(0, 16, 0, 0, -16, 0);
        assertTrue(beam.contains(3, 1, 0));
        assertFalse(beam.contains(6, 1, 0));
        assertFalse(beam.contains(0, 17, 0));
        assertFalse(beam.contains(0, -60, 0));
        var turned = new BlackTide.Beam(0, 16, 0, 0, -15, 13);
        assertTrue(turned.contains(0, 1, 13));
        assertFalse(turned.contains(0, 1, 0));
    }

    @Test void wallInTheBeamKeepsTheBackAlleyDark() {
        var side = new BlackTide.Beam(0, 5, 0, 0, -1, 1);
        BlackTide.Scene wall = (lamp, x, y, z) -> {
            if (z < 3) return null;
            return new BlackTide.Hit(x * 3 / z, 5 + (y - 5) * 3 / z, 3);
        };
        assertTrue(side.lit(wall, 0, 3, 2));
        assertFalse(side.lit(wall, 0, 1, 4));
    }

    @Test void fogClosesFromTheEdgesInFortyTicksWithoutLightingTheOldStreet() {
        var field = new FogField();
        BlackTide.Scene air = (source,x,y,z) -> null;
        field.receive(new BlackTide(0, 50, 12), new BlackTide.Beam(0, 16, 0, 0, -1, 0));
        assertTrue(field.opening(air, 3, 1, 0) > .95);
        field.receive(new BlackTide(20, 52, 13), new BlackTide.Beam(0, 16, 0, 0, -1, 1));
        assertTrue(field.opening(air, 3, 1, 0) < .05);
        assertTrue(field.opening(air, 0, 1, 0) > .95);
        assertTrue(field.opening(air, 0, 1, 15) > .95);
        field.receive(new BlackTide(40, 54, 14), null);
        assertEquals(0, field.opening(air, 0, 1, 0));
    }
}
