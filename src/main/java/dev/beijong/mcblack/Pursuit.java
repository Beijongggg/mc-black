package dev.beijong.mcblack;

/** Session state. Only first assembly starts the clock. Landing or disassembly cannot pause it. */
final class Pursuit {
    private Chase route;
    private BlackTide tide;

    void reset() {
        tide = null;
    }

    void advance(Chase destination, boolean assembled) {
        if (destination != route) {
            reset();
            route = destination;
        }
        if (assembled || tide != null) tide = route.after(tide == null ? 1 : tide.tick() + 1);
    }

    boolean inFog(Flight.Point position) {
        return tide != null && tide.height(position.x(), position.z()) >= position.y();
    }
}
