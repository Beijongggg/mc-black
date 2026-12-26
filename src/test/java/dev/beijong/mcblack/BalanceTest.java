package dev.beijong.mcblack;

import java.util.HashSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BalanceTest {
    final Flight flight = new Flight();
    final Flight.Airspace sky = new FlightTest.FlatField(160);
    final HashSet<BlockPos> parts = new HashSet<>();

    BalanceTest() {
        for (var p : Airframe.parts()) parts.add(new BlockPos(p.x(), p.y(), p.z()));
        var pilot = UUID.randomUUID();
        flight.board(pilot, Flight.Role.PILOT);
        for (int i = 0; i < 124; i++)
            flight.tick(pilot, new Flight.Controls(0, 0, true, false, 45), sky);
        flight.remove(pilot);
    }

    final RopeLadder ladder = new RopeLadder(flight, (x, y, z) -> parts.contains(new BlockPos(x, y, z)));

    void settle() {
        ladder.lower();
        for (int i = 0; i < 100; i++) {
            flight.balance(parts, sky);
            ladder.tick();
        }
    }

    double offset() {
        double distance = Math.hypot(ladder.foot().x() - ladder.head().x(), ladder.foot().z() - ladder.head().z());
        System.out.printf("aboard=%d cells=%d heightDifference=%.3f ladderOffset=%.3f%n",
                flight.aboard(), parts.size(), flight.world(-2, 0, 0).y() - flight.world(2, 0, 0).y(), distance);
        return distance;
    }

    @Test void firstCustomAssemblyTrimsOnlyTheTailAndKeepsThatReferenceAfterRebuilding() {
        var start = Helipad.Start.EMPTY.parts();
        assertTrue(start.isEmpty());
        var custom = new Flight(start);
        var body = new HashSet<BlockPos>();
        custom.trimFirstAssembly(body); // A failed attempt cannot consume the initial trim.
        for (int z = -9; z <= 0; z++) body.add(new BlockPos(0, -1, z));
        body.add(new BlockPos(1, -1, 0));
        custom.trimFirstAssembly(body);
        var pilot = UUID.randomUUID();
        custom.board(pilot, Flight.Role.PILOT);
        for (int i = 0; i < 124; i++)
            custom.tick(pilot, new Flight.Controls(0, 0, true, false, 0), sky);
        custom.remove(pilot);
        for (int i = 0; i < 20; i++) custom.balance(body, sky);
        double y = custom.position().y();
        assertEquals(y, custom.world(0, 0, -5).y(), .001, "long tail trimmed");
        assertTrue(custom.world(2, 0, 0).y() < y, "lateral load still matters");
        body.add(new BlockPos(0, -1, -10));
        custom.trimFirstAssembly(body);
        for (int i = 0; i < 20; i++) custom.balance(body, sky);
        assertTrue(custom.world(0, 0, -5).y() < y - .1, "new tail weight must lower the rear");
    }

    @Test void fiveAtOneDoorLeanTheCabinAndTwoCrossingToTheOtherSideRestoreTrim() {
        var ids = new UUID[5];
        Flight.Deck deck = (x,y,z) -> parts.contains(new BlockPos(x,y,z));
        for (int i = 0; i < ids.length; i++) {
            ids[i] = UUID.randomUUID();
            flight.board(ids[i], Flight.Role.CABIN);
            for (int j = 0; j < 85; j++) flight.walk(ids[i], 0, 1, 45, true, deck);
        }
        settle();
        var lean = flight.world(-2, 0, 0).y() - flight.world(2, 0, 0).y();
        double shifted = offset();
        assertTrue(shifted > 1.5);
        assertTrue(lean > .25, "five on the left must lower that side");
        for (int i = 0; i < 2; i++)
            for (int j = 0; j < 85; j++) flight.walk(ids[i], 0, -1, 45, true, deck);
        settle();
        assertEquals(5, flight.aboard());
        assertTrue(offset() < shifted * .6);
        assertTrue(Math.abs(flight.world(-2, 0, 0).y() - flight.world(2, 0, 0).y()) < lean / 2);
    }

    @Test void tiltedExtensionCannotSinkThroughAPlatformAndStillLandsLevel() {
        for (int x = 3; x <= 6; x++) parts.add(new BlockPos(x, -1, 1));
        settle();
        double y = flight.position().y();
        var field = new net.minecraft.world.phys.AABB(-25, y - 3.5, -25, 25, y - 1.30, 25);
        var landing = new Flight.Airspace() {
            public boolean clear(Flight.Point p) {
                return !new Clearance(p, flight.rotation(), parts).hits(field);
            }
            public boolean supported(Flight.Point p) { return true; }
        };
        assertFalse(landing.clear(flight.position()));
        var pilot = UUID.randomUUID();
        flight.board(pilot, Flight.Role.PILOT);
        for (int i = 0; i < 20; i++)
            flight.tick(pilot, new Flight.Controls(0, 0, false, true, 45), landing);
        assertTrue(flight.landed());
        assertEquals(flight.position().y(), flight.world(6, 0, 1).y(), .001);
    }

    @Test void actualExtensionLowersItsSideAndRemovingItLevelsTheCabin() {
        settle();
        double y = flight.position().y();
        assertEquals(y, flight.world(2, 0, 0).y(), .001);
        assertTrue(offset() < .05);
        for (int x = 3; x <= 6; x++) parts.add(new BlockPos(x, -1, 1));
        settle();
        assertTrue(offset() > 1.5);
        assertTrue(flight.world(2, 0, 0).y() < y - .1);
        assertTrue(flight.world(-2, 0, 0).y() > y + .1);
        assertTrue(flight.world(0, 0, 3).y() < y);
        var corner = flight.world(6, -1, 1);
        var local = flight.local(corner.x(), corner.y(), corner.z());
        assertEquals(6, local.x(), .0001);
        assertEquals(-1, local.y(), .0001);
        assertEquals(1, local.z(), .0001);
        parts.removeIf(p -> p.getX() > 2 && p.getY() == -1);
        settle();
        assertEquals(y, flight.world(2, 0, 0).y(), .001);
        assertTrue(offset() < .05);
    }
}
