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

    @Test void lookingDownRevealsTheStreetOnlyInsideTheOpening() {
        var field = new FogField();
        BlackTide.Scene air = (source,x,y,z) -> null;
        var tide = new BlackTide(0, 16, 7);
        field.receive(tide, null);
        var dark = FogMesh.capture(field, air, 0, 16, 0);
        assertTrue(dark.stream().anyMatch(q -> nearStreet(q.a()) && q.a().alpha() > 145));
        field.receive(tide, new BlackTide.Beam(0, 16, 0, 0, -1, 0));
        var lit = FogMesh.capture(field, air, 0, 16, 0);
        assertTrue(lit.stream().noneMatch(q -> nearStreet(q.a()) && q.a().alpha() > 40));
        assertTrue(lit.stream().anyMatch(q -> q.a().x() > 6 && q.a().alpha() > 145));
    }

    private static boolean nearStreet(FogMesh.Vertex v) {
        return Math.abs(v.x()) < 1 && Math.abs(v.z()) < 1;
    }

    @Test void submersionHidesDistantPursuersWithoutBlindingTheClimber() {
        var field = new FogField();
        field.receive(new BlackTide(18, 60, 8), null);
        var ground = FogMesh.capture(field, (source,x,y,z) -> null, 0, 1.6, 0);
        assertTrue(ground.stream().anyMatch(q -> Math.abs(q.a().y() - 1.6) < 1
                && q.a().z() > 8 && q.a().z() < 25 && q.a().alpha() > 80));
        assertTrue(ground.stream().noneMatch(q -> nearStreet(q.a()) && q.a().y() < 3));
    }

    @Test void bothViewsSeeTheSameRimAndItStopsAtTheBuilding() {
        var field = new FogField();
        var beam = new BlackTide.Beam(0, 14, 0, 0, -1, 1);
        field.receive(new BlackTide(88, 32, 8), beam);
        // A floor at y=0, and a wall across the middle of the projected spot at z=14.
        BlackTide.Scene courtyard = (lamp, x, y, z) -> {
            double floor = y <= 0 ? 14 / (14 - y) : Double.POSITIVE_INFINITY;
            double wall = z >= 14 ? 14 / z : Double.POSITIVE_INFINITY;
            double t = Math.min(floor, wall);
            return t > 1 ? null : new BlackTide.Hit(t*x, 14+t*(y-14), t*z);
        };
        var sky = litTiles(FogMesh.capture(field, courtyard, 1, 17, 0));
        var road = litTiles(FogMesh.capture(field, courtyard, -3, 2, 12));
        assertEquals(sky, road);
        assertTrue(sky.stream().anyMatch(v -> v.y() < .1 && v.z() < 12));
        assertTrue(sky.stream().anyMatch(v -> v.y() > 2 && v.z() > 13.9));
        assertTrue(sky.stream().noneMatch(v -> v.z() > 14.01));
    }

    private static java.util.List<FogMesh.Vertex> litTiles(java.util.List<FogMesh.Quad> mesh) {
        return mesh.stream().map(FogMesh.Quad::a)
                .filter(v -> (v.argb() >> 16 & 255) > 200 && v.alpha() > 45).toList();
    }

    @Test void aPursuersWakeMovesWithItsActualFeetAndDisappearsAboveTheFog() {
        var field = new FogField();
        field.receive(new BlackTide(120, 40, 6), null);
        var road = FogMesh.wake(field, 6, 0, 10, 4);
        assertFalse(road.isEmpty());
        assertTrue(road.stream().allMatch(q -> Math.abs(q.a().x()-6)<.8 && Math.abs(q.a().z()-10)<.8));
        assertTrue(FogMesh.wake(field, 6, 10, 10, 4).isEmpty());
    }

    @Test void peopleAtTheLadderCanSeeLightInTheAirWithoutAnOpaqueCurtain() {
        var field = new FogField();
        field.receive(new BlackTide(50, 30, 8), new BlackTide.Beam(0, 12, 0, 0, -1, 0));
        var frame = FogMesh.capture(field, (lamp,x,y,z) -> null, 3, 1.6, 0);
        var shaft = frame.stream().map(FogMesh.Quad::a)
                .filter(v -> v.y() > 2 && v.y() < 7 && (v.argb() >> 16 & 255) > 210).toList();
        assertFalse(shaft.isEmpty());
        assertTrue(shaft.stream().allMatch(v -> v.alpha() < 36));
    }
}
