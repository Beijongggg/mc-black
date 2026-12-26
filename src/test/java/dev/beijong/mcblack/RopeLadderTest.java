package dev.beijong.mcblack;

import java.util.HashSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RopeLadderTest {
    final Flight flight = new Flight();
    final Flight.Airspace sky = new FlightTest.FlatField(160);
    final HashSet<BlockPos> parts = new HashSet<>();
    final Flight.Deck deck = (x,y,z) -> parts.contains(new BlockPos(x,y,z));
    final RopeLadder ladder = new RopeLadder(flight, deck);
    final UUID pilot = UUID.randomUUID();

    RopeLadderTest() {
        for (var p : Airframe.parts()) parts.add(new BlockPos(p.x(), p.y(), p.z()));
        flight.board(pilot, Flight.Role.PILOT);
        for (int i = 0; i < 120; i++)
            flight.tick(pilot, new Flight.Controls(0, 0, true, false, 0), sky);
        ladder.lower();
    }

    void fly(int ticks, int left) {
        for (int i = 0; i < ticks; i++) {
            flight.tick(pilot, new Flight.Controls(0, left, false, false, 0), sky);
            flight.balance(parts, sky);
            ladder.tick();
        }
    }

    double trail() { return ladder.foot().x() - ladder.head().x(); }

    @Test void twoCanCatchTheSwingButCountOnlyOnceBackOnSolidDeck() {
        for (int i = 0; i < 4; i++) flight.board(UUID.randomUUID(), Flight.Role.CABIN);
        fly(10, 1);
        var a = UUID.randomUUID();
        var b = UUID.randomUUID();
        var grab = ladder.foot();
        assertFalse(ladder.grab(a, new Flight.Point(grab.x() - 4, grab.y(), grab.z())));
        assertTrue(ladder.grab(a, grab));
        assertTrue(ladder.grab(b, grab));
        assertFalse(ladder.haul());
        assertTrue(ladder.deployed());
        fly(14, 0);
        var hanging = ladder.climb(a, 0);
        assertTrue(hanging.x() > grab.x() + 1);
        assertEquals(ladder.foot().y(), hanging.y(), .001);
        assertTrue(ladder.foot().x() - hanging.x() >= .3, "keep the climber outside the rungs");
        assertEquals(5, flight.aboard());
        for (int i = 0; i < 45; i++) {
            fly(1, 0);
            ladder.climb(a, 1);
        }
        assertTrue(ladder.climb(a, 0).y() > grab.y() + 6);
        assertEquals(5, flight.aboard());
        finishClimbing(a);
        assertEquals(6, flight.aboard());
        assertFalse(ladder.haul());
        finishClimbing(b);
        assertEquals(7, flight.aboard());
        assertTrue(ladder.haul());
        assertFalse(ladder.deployed());
        assertFalse(ladder.grab(UUID.randomUUID(), grab));
    }

    private void finishClimbing(UUID id) {
        for (int i = 0; i < 110 && ladder.holding(id); i++) {
            fly(1, 0);
            ladder.climb(id, 1);
        }
        assertTrue(flight.walking(id));
        assertTrue(flight.crew().get(id).x() < -1.5);
    }

    @Test void descendFromTheDoorToANarrowLedgeFifteenBlocksBelowAndClimbBack() {
        var a = UUID.randomUUID();
        flight.board(a, Flight.Role.CABIN);
        assertFalse(ladder.descend(a));
        for (int i = 0; i < 15; i++) flight.walk(a, 0, -1, 0, false, deck);
        assertTrue(ladder.descend(a));
        assertEquals(1, flight.aboard());
        double ledge = flight.position().y() - 15;
        Flight.Point last = null;
        for (int i = 0; i < 100 && ladder.holding(a); i++) {
            fly(1, 0);
            double drop = ladder.head().y() - ladder.foot().y();
            assertTrue(ladder.foot().y() <= ledge);
            ladder.stopAt(16 * (ladder.head().y() - ledge) / drop);
            last = ladder.climb(a, -1);
        }
        assertFalse(ladder.holding(a));
        assertNotNull(last);
        assertEquals(ledge, last.y(), .001);
        assertFalse(ladder.grab(a, new Flight.Point(last.x(), ledge - 3, last.z())));
        assertTrue(ladder.grab(a, last));
        finishClimbing(a);
        assertEquals(2, flight.aboard());
    }

    @Test void movingLadderLagsThenOvershootsAndReturnsAfterBraking() {
        fly(60, 0);
        double resting = trail();
        fly(10, 1);
        assertTrue(trail() < resting - 1);
        double overshoot = 0, swingBack = 0;
        for (int i = 0; i < 70; i++) {
            fly(1, 0);
            overshoot = Math.max(overshoot, trail() - resting);
            if (overshoot > .8) swingBack = Math.min(swingBack, trail() - resting);
        }
        assertTrue(overshoot > .8);
        assertTrue(swingBack < -.3);
        fly(80, 0);
        assertEquals(resting, trail(), .05);
    }
}
