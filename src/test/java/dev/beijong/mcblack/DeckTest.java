package dev.beijong.mcblack;

import java.util.HashSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DeckTest {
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
