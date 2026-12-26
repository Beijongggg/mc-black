package dev.beijong.mcblack;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class GateSceneTest {
    @Test
    void bothGatesLeaveRoomForRotorAndOutboardDeck() {
        for (var scene : GateScene.values()) {
            var frame = scene.frame();
            assertTrue(frame.containsValue("obsidian"));
            for (var block : frame.keySet()) {
                assertFalse(Math.abs(block.x()) <= 12 && Math.abs(block.y()) <= 9,
                    () -> scene + " blocks the approach at " + block);
            }
        }
    }

    @Test
    void lastPearlAloneStartsTheEclipseAndLightsTheLastSocket() {
        var ring = new GateScene.Opening(GateScene.END, 0);
        for (int pearls = 0; pearls < 3; pearls++) {
            for (int t = 0; t < 80; t++) ring.tick(0, pearls);
            assertEquals(0, ring.progress());
            assertEquals(pearls, ring.litSockets());
        }
        ring.tick(90, 3);
        assertEquals(3, ring.litSockets());
        assertTrue(ring.progress() > 0 && ring.progress() < 1);
        for (int t = 0; t < 60; t++) ring.tick(90, 3);
        assertEquals(1, ring.progress());
        assertEquals(1, new GateScene.Opening(GateScene.END, 3).progress());
    }

    @Test
    void approachPartsTheLavaWithoutClosingOnDeparture() {
        var rift = new GateScene.Opening(GateScene.NETHER, 0);
        for (int t = 0; t < 70; t++) rift.tick(100, 0);
        assertEquals(0, rift.progress());
        for (int t = 0; t < 30; t++) rift.tick(60, 0);
        assertEquals(.5, rift.progress(), .001);
        for (int t = 0; t < 50; t++) rift.tick(10, 0);
        rift.tick(120, 0);
        assertEquals(1, rift.progress());
    }
}
