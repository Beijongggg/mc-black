package dev.beijong.mcblack;

import java.util.HashSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DeckTest {
    @Test void aCrouchingBuilderCanTargetTheOuterFaceButCannotBuildThroughTheHull() {
        var deck = new HashSet<BlockPos>();
        for (var p : Airframe.parts()) deck.add(new BlockPos(p.x(), p.y(), p.z()));
        var eye = new Vec3(-2.72, 1.27, 0);
        var hit = Deck.aim(eye, new Vec3(.25, -1.77, 0).normalize(), 4.5, deck);
        assertEquals(new BlockPos(-2, -1, 0), hit.getBlockPos());
        assertEquals(Direction.WEST, hit.getDirection());
        assertEquals(new BlockPos(-3, -1, 0), hit.getBlockPos().relative(hit.getDirection()));
        assertNull(Deck.aim(eye, new Vec3(-1, 0, 0), 4.5, deck));
        assertNull(Deck.aim(eye, new Vec3(.25, -1.77, 0).normalize(), 1, deck));
    }

    @Test void onlyRemoveTheTipOfAnExtensionSoNoFloatingPiecesRemain() {
        var parts = new HashSet<BlockPos>();
        for (var p : Airframe.parts()) parts.add(new BlockPos(p.x(), p.y(), p.z()));
        var root = new BlockPos(3, -1, 0);
        assertTrue(Deck.canExtend(parts, root));
        parts.add(root);
        assertFalse(Deck.canExtend(parts, root));
        assertFalse(Deck.canExtend(parts, root.east(2)));
        parts.add(root.east());
        assertFalse(Deck.canDetach(parts, root));
        assertTrue(Deck.canDetach(parts, root.east()));
        assertFalse(Deck.canDetach(parts, new BlockPos(0, -1, 0)));
    }

    @Test void walkThroughEitherDoorReturnThenFallOffTheExtension() {
        var blocks = new HashSet<BlockPos>();
        Flight.Deck deck = (x, y, z) -> blocks.contains(new BlockPos(x, y, z));
        for (var p : Airframe.parts()) blocks.add(new BlockPos(p.x(), p.y(), p.z()));
        blocks.add(new BlockPos(3, -1, 0));
        var flight = new Flight();
        var id = UUID.randomUUID();
        flight.board(id, Flight.Role.CABIN);
        for (int i = 0; i < 10; i++) flight.walk(id, 1, 0, -90, false, deck);
        assertEquals(3, flight.crew().get(id).x(), .01);
        for (int i = 0; i < 20; i++) flight.walk(id, 1, 0, 90, false, deck);
        assertEquals(-1, flight.crew().get(id).x(), .01);
        for (int i = 0; i < 100; i++) flight.walk(id, 1, 0, -90, true, deck);
        assertTrue(flight.crew().get(id).x() > 3.5);
        flight.walk(id, 1, 0, -90, false, deck);
        assertEquals(0, flight.aboard());
    }
}
