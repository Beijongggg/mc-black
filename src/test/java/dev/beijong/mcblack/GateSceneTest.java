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
}
