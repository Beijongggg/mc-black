package dev.beijong.mcblack;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PursuitTest {
    @Test void frontFillsLowStreetsBeforeRoofsAndCanBeOutrunButNotOutwaited() {
        var route = Chase.OVERWORLD;
        assertTrue(route.after(60 * 20).height(0, 0) < 159);
        var yard = route.after(85 * 20);
        assertTrue(yard.height(0, 190) > 124);
        assertTrue(yard.height(0, 190) < 132);
        assertTrue(yard.height(8, 420) < 139);
        assertTrue(route.after(190 * 20).height(-19, 535) > 154);
        assertTrue(route.after(12 * 60 * 20).height(0, 700) > 320);
    }

    @Test void netherHasTimeToCollectPearlsAndEndNeverFloodsTheIsland() {
        assertTrue(Chase.NETHER.after(60 * 20).height(0, 0) < 75);
        assertTrue(Chase.NETHER.after(200 * 20).height(0, 550) < 59);
        assertTrue(Chase.NETHER.after(250 * 20).height(0, 550) > 75);
        for (int tick : new int[]{0, 72000, 144000}) {
            double edge = Chase.END.after(tick).height(0, 65);
            assertTrue(edge > 20 && edge < 30);
        }
    }

    @Test void aPilotOrClimberBreathesHardBeforeTakingDamageAtThreeSecondsAndDyingAtEight() {
        var person = new Exposure();
        boolean heardBreathing = false;
        for (int i = 1; i < 60; i++) {
            var result = person.step(true, false);
            heardBreathing |= result == Exposure.Effect.BREATH;
            assertNotEquals(Exposure.Effect.HURT, result);
            assertNotEquals(Exposure.Effect.DIE, result);
        }
        assertTrue(heardBreathing);
        assertEquals(Exposure.Effect.HURT, person.step(true, false));
        for (int i = 61; i < 160; i++) assertNotEquals(Exposure.Effect.DIE, person.step(true, false));
        assertEquals(Exposure.Effect.DIE, person.step(true, false));
    }

    @Test void movingTheBeamOffTwoPeopleLeavesTenAndFourSecondsRespectively() {
        var fresh = new Exposure();
        var hurt = new Exposure();
        for (int i = 0; i < 120; i++) hurt.step(true, false);
        for (int i = 0; i < 200; i++) {
            assertEquals(Exposure.Effect.NONE, fresh.step(true, true));
            assertEquals(Exposure.Effect.NONE, hurt.step(true, true));
        }
        for (int i = 1; i <= 200; i++) {
            var first = fresh.step(true, false);
            if (i == 100) assertEquals(Exposure.Effect.HURT, first);
            if (i < 100) assertNotEquals(Exposure.Effect.HURT, first);
            assertEquals(i == 200, first == Exposure.Effect.DIE);
            if (i <= 80) assertEquals(i == 80, hurt.step(true, false) == Exposure.Effect.DIE);
        }
    }

    @Test void quickSweepsCannotRenewGrace() {
        var person = new Exposure();
        for (int i = 0; i < 120; i++) person.step(true, false);
        person.step(true, true);
        for (int i = 0; i < 40; i++) person.step(true, i % 4 == 1);
        for (int i = 0; i < 39; i++) {
            person.step(true, true);
            person.step(true, false);
        }
        assertEquals(Exposure.Effect.DIE, person.step(true, false));
    }

    @Test void cleanAirResetsOnlyTheEscapedPlayer() {
        var escaped = new Exposure();
        var trapped = new Exposure();
        for (int i = 0; i < 159; i++) {
            escaped.step(true, false);
            trapped.step(true, false);
        }
        assertEquals(Exposure.Effect.NONE, escaped.step(false, false));
        assertNotEquals(Exposure.Effect.DIE, escaped.step(true, false));
        assertEquals(Exposure.Effect.DIE, trapped.step(true, false));
    }

    @Test void approachingEachYardWarnsTwoSecondsBeforeBreakingGroundExactlyOnce() {
        for (boolean rising : new boolean[]{false, true}) {
            var quake = new YardQuake(rising);
            var site = quake.center();
            int z = rising ? 420 : 190;
            assertEquals(z, site.getZ());
            assertEquals(-1, quake.advance(new Flight.Point(0, 160, z - 60)));
            var near = new Flight.Point(0, 160, z - 35);
            assertEquals(0, quake.advance(near));
            for (int i = 1; i < 40; i++) assertEquals(-1, quake.advance(near));
            for (int step = 1; step <= 8; step++) {
                assertEquals(step, quake.advance(near));
                for (int i = 0; i < 3; i++) assertEquals(-1, quake.advance(near));
            }
            for (int i = 0; i < 100; i++) assertEquals(-1, quake.advance(near));
        }
    }

    @Test void zombiesHaveAWalkableApproachFromBehindARidge() {
        var column = new java.util.HashMap<Integer, Integer>();
        SupplySite.build((x, y, z, block) -> {
            if (x == 0 && !block.equals("air")) column.merge(z, y, Math::max);
        }, SupplySite.Kind.YARD);
        int top = 0;
        for (int z = -28; z < -10; z++) {
            assertNotNull(column.get(z));
            assertTrue(Math.abs(column.get(z) - column.get(z + 1)) <= 1);
            top = Math.max(top, column.get(z));
        }
        assertTrue(top - column.get(-28) >= 3);
        assertEquals(0, column.get(-11));
    }

    @Test void reinforcementsComeFromStreetCornerAndBeyondRidgeButStayBounded() {
        var yard = new net.minecraft.core.BlockPos(0,124,190);
        assertTrue(Horde.arrivals(Chase.OVERWORLD.after(200), yard, 0).isEmpty());
        var wave = Horde.arrivals(Chase.OVERWORLD.after(2000), yard, 0);
        assertTrue(wave.stream().anyMatch(p -> p.getZ() < 165));
        assertTrue(wave.stream().anyMatch(p -> p.getZ() > 200 && p.getX() < -8));
        assertTrue(wave.stream().anyMatch(p -> p.getX() > 0));
        assertTrue(wave.size() <= 4);
        assertTrue(Horde.arrivals(Chase.OVERWORLD.after(2001), yard, 0).isEmpty());
        assertNotEquals(wave, Horde.arrivals(Chase.OVERWORLD.after(2010), yard, 0));
        assertEquals(1, Horde.arrivals(Chase.OVERWORLD.after(2010), yard, 31).size());
        assertTrue(Horde.arrivals(Chase.OVERWORLD.after(2040), yard, 32).isEmpty());
    }

    @Test void preparationIsFreeButDisassemblyCannotStopTheChaseAndRecoveryStartsAFreshClock() {
        var run = new Pursuit();
        var point = new Flight.Point(0, 159, 0);
        for (int i = 0; i < 6000; i++) run.advance(Chase.OVERWORLD, false);
        assertFalse(run.inFog(point));
        run.advance(Chase.OVERWORLD, true);
        for (int i = 0; i < 4000; i++) run.advance(Chase.OVERWORLD, false);
        assertTrue(run.inFog(point));
        run.reset();
        assertFalse(run.inFog(point));
        for (int i = 0; i < 4000; i++) run.advance(Chase.OVERWORLD, true);
        run.advance(Chase.NETHER, true);
        assertFalse(run.inFog(new Flight.Point(0, 75, 0)));
    }

    @Test void everyScheduledWaveStartsOnSolidFloorWithTwoBlocksOfHeadroom() {
        var site = new net.minecraft.core.BlockPos(0,124,190);
        var solid = new java.util.HashSet<net.minecraft.core.BlockPos>();
        SupplySite.build((x,y,z,block) -> {
            if (block.equals("air")) solid.remove(site.offset(x,y,z));
            else solid.add(site.offset(x,y,z));
        }, SupplySite.Kind.YARD);
        for (int tick = 2000; tick < 2050; tick += 10) {
            for (var feet : Horde.arrivals(Chase.OVERWORLD.after(tick),site,0)) {
                assertTrue(solid.contains(feet.below()), feet.toString());
                assertFalse(solid.contains(feet), feet.toString());
                assertFalse(solid.contains(feet.above()), feet.toString());
            }
        }
    }
}
