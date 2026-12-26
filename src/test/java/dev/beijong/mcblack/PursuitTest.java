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
}
