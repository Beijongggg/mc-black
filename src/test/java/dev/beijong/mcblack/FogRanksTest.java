package dev.beijong.mcblack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FogRanksTest {
    @Test void sweepRevealsMovingRanksOnlyOverClearStreetAndRidgeAwayFromTheCrew() {
        var yard = new YardQuake(false).center();
        var blocks = new HashSet<BlockPos>();
        SupplySite.build((x,y,z,b) -> {
            if (b.equals("air")) blocks.remove(yard.offset(x,y,z));
            else blocks.add(yard.offset(x,y,z));
        }, SupplySite.Kind.YARD);
        BlackTide.Scene open = (lamp,x,y,z) -> null;
        var field = new FogField();
        for (var beam : List.of(new BlackTide.Beam(2,140,193,-15,-14,4),
                new BlackTide.Beam(2,140,193,-4,-10,-24))) {
            var before = new ArrayList<FogMesh.Quad>();
            field.receive(Chase.OVERWORLD.after(2000), beam);
            int count = FogRanks.draw(field, open, yard, feet -> {
                assertTrue(blocks.contains(feet.below()));
                assertFalse(blocks.contains(feet) || blocks.contains(feet.above()));
                return true;
            }, before);
            assertTrue(count >= 12 && count <= 160, "illuminated column " + count);
            var after = new ArrayList<FogMesh.Quad>();
            field.receive(Chase.OVERWORLD.after(2008), beam);
            FogRanks.draw(field, open, yard, feet -> true, after);
            assertFalse(after.isEmpty());
            assertNotEquals(before, after);
            var blocked = new ArrayList<FogMesh.Quad>();
            assertEquals(0, FogRanks.draw(field, open, yard, feet -> false, blocked));
            assertEquals(0, FogRanks.draw(field, (lamp,x,y,z) -> new BlackTide.Hit(2,139,193), yard,
                    feet -> true, blocked));
            assertTrue(blocked.isEmpty());
        }
    }
}
