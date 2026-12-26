package dev.beijong.mcblack;

import java.util.ArrayDeque;

/** Local optical wake. The server handles each player's exposure separately. */
public final class FogField {
    private static final int CLOSING_TICKS = 40;
    private record Flash(long tick, BlackTide.Beam beam) {}

    private final ArrayDeque<Flash> flashes = new ArrayDeque<>();
    private BlackTide tide;
    private BlackTide.Beam beam;

    public void receive(BlackTide next, BlackTide.Beam light) {
        if (tide != null && next.tick() <= tide.tick()) flashes.clear();
        tide = next;
        beam = light;
        while (!flashes.isEmpty() && next.tick() - flashes.getLast().tick() >= CLOSING_TICKS) flashes.removeLast();
        if (light != null) {
            if (!flashes.isEmpty() && flashes.getFirst().beam().equals(light)) flashes.removeFirst();
            flashes.addFirst(new Flash(next.tick(), light));
        }
    }

    public BlackTide tide() { return tide; }
    public BlackTide.Beam beam() { return beam; }

    public double opening(BlackTide.Scene scene, double x, double y, double z) {
        double clear = 0;
        for (var flash : flashes) {
            double remaining = 1 - (tide.tick() - flash.tick()) / (double) CLOSING_TICKS;
            double radial = flash.beam().radial(x, y, z);
            double amount = Math.min(1, (remaining - radial) * 9);
            if (amount <= clear) continue;
            if (scene.trace(flash.beam(), x, y, z) == null) clear = amount;
            if (clear == 1) break;
        }
        return clear;
    }
}
