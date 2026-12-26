package dev.beijong.mcblack;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ClearanceTest {
    @Test void tailAndNewPlatformClearOnlyWhenTheActualBlocksDo() {
        var blocks = new HashSet<>(Set.of(Assembly.CONTROL, new BlockPos(0, 1, -10), Assembly.HUB.east(7)));
        var deck = new Flight.Point(0.5, 160, 0.5);
        var ship = new Clearance(deck, 0, blocks);
        assertTrue(ship.hits(new AABB(0, 161, -10, 1, 162, -9)));
        assertFalse(ship.hits(new AABB(0, 161, -9, 1, 162, -8)));
        assertTrue(ship.hits(new AABB(4, 164, 4, 5, 165, 5)));
        AABB dock = new AABB(5, 159, 0, 6, 160, 1);
        assertFalse(ship.hits(dock));
        blocks.add(new BlockPos(5, -1, 0));
        assertTrue(new Clearance(deck, 0, blocks).hits(dock));
        assertFalse(new Clearance(deck, 90, blocks).hits(dock));
        assertTrue(new Clearance(deck, 90, blocks).hits(new AABB(0, 159, 5, 1, 160, 6)));
        assertFalse(new Clearance(deck, 45, blocks).hits(new AABB(-10, 158, -10, 10, 159, 10)));
    }

    @Test void pilotCannotSwingTheTailThroughAWallWhileHovering() {
        Flight flight = new Flight();
        var pilot = java.util.UUID.randomUUID();
        var wall = new AABB(1, 160, -11, 2, 165, -8);
        var tail = Set.of(new BlockPos(0, 0, -10));
        var sky = new Flight.Airspace() {
            public boolean clear(Flight.Point deck) {
                return !new Clearance(deck, flight.yaw(), tail).hits(wall);
            }
            public boolean supported(Flight.Point deck) { return true; }
        };
        flight.board(pilot, Flight.Role.PILOT);
        for (int i = 0; i < 60; i++) flight.tick(pilot, new Flight.Controls(0, 0, true, false, 0), sky);
        assertTrue(flight.airborne());
        flight.tick(pilot, new Flight.Controls(0, 0, false, false, 90), sky);
        assertEquals(0, flight.yaw());
        flight.tick(pilot, new Flight.Controls(0, 0, false, false, -90), sky);
        assertTrue(flight.yaw() < 0);
    }
}
