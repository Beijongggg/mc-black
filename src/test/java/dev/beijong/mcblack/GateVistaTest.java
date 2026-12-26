package dev.beijong.mcblack;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class GateVistaTest {
    @Test
    void thirdPearlChangesTheDistantShoreWhileTheLandingStaysVisible() {
        var ring = new GateScene.Opening(GateScene.END, 2);
        for (int tick = 0; tick < 80; tick++) ring.tick(0, 2);
        var before = observe(GateScene.END, ring.progress());
        assertTrue(before.redSky);
        assertFalse(before.stars);
        for (int tick = 0; tick < 61; tick++) ring.tick(180, 3);
        var after = observe(GateScene.END, ring.progress());
        assertTrue(after.stars && after.night);
        assertFalse(after.redSky);
    }

    @Test
    void theLavaRetreatsFromTheFlightLineAndTheFogReachesOutOfTheCanyon() {
        var closed = observe(GateScene.NETHER, 0);
        var open = observe(GateScene.NETHER, 1);
        assertTrue(closed.redSky && closed.lavaInFront);
        assertFalse(open.lavaInFront);
        assertTrue(open.distantSmoke && open.smokeAtSill);
    }

    @Test
    void starsReachFarBeyondTheRimAndTheFlashClearsTheFlightLine() {
        var opening = observe(GateScene.END, .5);
        var stable = observe(GateScene.END, 1);
        assertTrue(opening.flash);
        assertFalse(stable.flash);
        assertTrue(stable.farStars && stable.stars);
    }

    @Test
    void islandsOfCrustMoveWithTheHotFlow() {
        var before = observe(GateScene.NETHER, 0);
        var later = new View(GateScene.NETHER);
        GateVista.draw(GateScene.NETHER, 0, 212, later::vertex);
        assertTrue(before.crust > 0 && later.crust > 0);
        assertNotEquals(before.crustHeight, later.crustHeight);
    }

    private static View observe(GateScene scene, double opening) {
        var view = new View(scene);
        GateVista.draw(scene, opening, 200, view::vertex);
        return view;
    }

    private static class View {
        final GateScene scene;
        View(GateScene scene) { this.scene = scene; }

        int crust;
        double crustHeight;
        boolean farStars, flash, redSky, night, stars, distantSmoke, smokeAtSill, lavaInFront;

        void vertex(double x, double y, double z, int color) {
            int alpha = color >>> 24, red = color >> 16 & 255, blue = color & 255;
            if (alpha < 45) return;
            if (blue > 210 && red > 100 && alpha > 150 && z > 10 && Math.hypot(x, y) < 13) farStars = true;
            if (blue > 220 && red > 120 && Math.abs(y) < .1 && Math.abs(x) < 17 && z < 0) flash = true;
            if (Math.abs(x) > 50 && y > 15) {
                if (red > 90 && red > 2 * blue) redSky = true;
                if (red < 40 && blue > red) night = true;
            }
            if (Math.hypot(x, y) < 15 && Math.abs(z) < 5 && blue > 210 && alpha > 180) stars = true;
            if (scene == GateScene.NETHER && alpha > 215 && Math.abs(x) < 14 && Math.abs(y) < 9
                    && Math.abs(z) < 7 && red < 90 && blue < 55) {
                crust++;
                crustHeight += y;
            }
            if (red > 205 && blue < 100 && alpha > 205 && Math.abs(x) < 12 && Math.abs(y) < 9
                    && Math.abs(z) < 7) lavaInFront = true;
            if (blue < 58 && red < 40 && alpha > 120) {
                if (z < -27 && y < -18) distantSmoke = true;
                if (Math.abs(x) < 14 && y > -14 && y < -8 && Math.abs(z) < 7) smokeAtSill = true;
            }
            if (scene == GateScene.END && Math.abs(x) < 7 && y < -10 && y > -16 && z < -2 && z > -18) {
                fail("effects on the pearl platform or ladder");
            }
        }
    }
}
