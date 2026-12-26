package dev.beijong.mcblack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Gate-relative blocks. Flight approaches along +Z. The origin is the centre of the opening. */
public enum GateScene {
    NETHER, END;

    public record Cell(int x, int y, int z) {}
    public static final List<Cell> SOCKETS = List.of(
            new Cell(-3, -15, -3), new Cell(0, -15, -3), new Cell(3, -15, -3));

    public Map<Cell, String> frame() {
        Map<Cell, String> blocks = new LinkedHashMap<>();
        if (this == NETHER) {
            for (int x = -20; x <= 20; x++) {
                for (int y = -17; y <= 17; y++) {
                    int depth = Math.max(Math.abs(x) - 18, Math.abs(y) - 15);
                    if (depth < 0) continue;
                    blocks.put(new Cell(x, y, 0), "obsidian");
                    boolean seam = depth == 0 || depth == 2 && (Math.abs(x) + Math.abs(y)) % 7 == 0;
                    blocks.put(new Cell(x, y, -1), seam ? "shroomlight" : "obsidian");
                    if (seam) blocks.put(new Cell(x, y, -2), "red_stained_glass");
                }
            }
            for (int side : new int[]{-1, 1}) {
                for (int y = -22; y <= 22; y++) {
                    blocks.put(new Cell(19 * side, y, -2), "obsidian");
                    if (Math.abs(y) > 17) blocks.put(new Cell(19 * side, y, -3), "magma_block");
                }
            }
        } else {
            for (int x = -20; x <= 20; x++) {
                for (int y = -20; y <= 20; y++) {
                    double radius = Math.hypot(x, y);
                    if (radius < 17 || radius >= 20.5) continue;
                    blocks.put(new Cell(x, y, 0), "obsidian");
                    boolean spoke = Math.abs(Math.sin(8 * Math.atan2(y, x))) < .22;
                    blocks.put(new Cell(x, y, -1), spoke ? "gold_block" :
                            radius < 18.1 ? "crying_obsidian" : "polished_blackstone_bricks");
                    if (spoke && radius > 18.5) blocks.put(new Cell(x, y, -2), "shroomlight");
                }
            }
            for (int x = -6; x <= 6; x++) {
                for (int z = -8; z < 0; z++) {
                    blocks.put(new Cell(x, -16, z), Math.abs(x) == 6 ? "gold_block" : "polished_blackstone_bricks");
                }
            }
            for (var socket : SOCKETS) {
                blocks.put(new Cell(socket.x(), socket.y() - 1, socket.z()), "gold_block");
                blocks.put(socket, "black_concrete");
            }
        }
        return blocks;
    }

    /** Visual progress only. Permission to travel belongs to the flight controller. */
    public static final class Opening {
        private final GateScene gate;
        private int lit;
        private int elapsed;

        public Opening(GateScene gate, int installed) {
            this.gate = gate;
            lit = gate == END ? Math.clamp(installed, 0, SOCKETS.size()) : 0;
            if (lit == SOCKETS.size()) elapsed = 60;
        }

        public void tick(double distance, int installed) {
            if (gate == END) lit = Math.clamp(installed, lit, SOCKETS.size());
            boolean triggered = gate == END ? lit == SOCKETS.size() : distance <= 64;
            if (triggered || elapsed > 0) elapsed = Math.min(60, elapsed + 1);
        }

        public int litSockets() { return lit; }

        public double progress() {
            double t = elapsed / 60.0;
            return t * t * (3 - 2 * t);
        }
    }
}
