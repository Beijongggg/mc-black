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
        for (int tick = 0; tick < 61; tick++) ring.tick(128, 3);
        var after = observe(GateScene.END, ring.progress());
        assertTrue(after.stars && after.night);
        assertFalse(after.redSky);
    }

    private static View observe(GateScene scene, double opening) {
        var view = new View();
        GateVista.draw(scene, opening, 200, view::vertex);
        return view;
    }

    private static class View {
        boolean redSky, night, stars;

        void vertex(double x, double y, double z, int color) {
            int alpha = color >>> 24, red = color >> 16 & 255, blue = color & 255;
            if (alpha < 45) return;
            if (Math.abs(x) > 50 && y > 15) {
                if (red > 90 && red > 2 * blue) redSky = true;
                if (red < 40 && blue > red) night = true;
            }
            if (Math.hypot(x, y) < 15 && Math.abs(z) < 5 && blue > 210 && alpha > 180) stars = true;
            if (Math.abs(x) < 7 && y < -10 && y > -16 && z < -2 && z > -18) {
                fail("effects on the pearl platform or ladder");
            }
        }
    }
}
