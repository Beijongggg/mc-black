package dev.beijong.mcblack;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AssemblyTest {
    @Test void onlyAttachedCrewPlacedBlocksJoinTheAirframe() {
        BlockPos core = new BlockPos(0, -1, 0);
        var built = new HashSet<>(Set.of(core, core.east(), core.east(2), core.east(3), core.north(2)));
        assertEquals(Set.of(core, core.east(), core.east(2), core.east(3)), Assembly.connected(built));
        built.remove(core.east());
        assertEquals(Set.of(core), Assembly.connected(built));
        built.remove(core);
        assertTrue(Assembly.connected(built).isEmpty());
    }
}
