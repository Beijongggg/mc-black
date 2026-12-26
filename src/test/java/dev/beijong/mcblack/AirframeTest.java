package dev.beijong.mcblack;

import net.minecraft.core.BlockPos;
import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class AirframeTest {

    @Test void prebuiltBlocksJoinTheControllerByFaces() {
        var parts = Airframe.parts();
        assertTrue(parts.contains(new Airframe.Part("lodestone", 0, -1, 0)));
        assertTrue(parts.contains(new Airframe.Part("iron_block", 0, 3, 0)));
        assertTrue(parts.contains(new Airframe.Part("iron_block", 0, 4, 0)));
        assertTrue(parts.size() <= 240);
        var built = new HashSet<BlockPos>();
        for (var p : parts) {
            assertTrue(built.add(new BlockPos(p.x(), p.y(), p.z())), "两个方块不能占同一格");
            assertTrue(p.y() >= -1 && p.y() <= 4 && Math.abs(p.x()) <= 10 && Math.abs(p.z()) <= 12);
        }
        assertEquals(built, Assembly.connected(built), "按现场装配后应保留全部预搭方块");
        for (var seat : Flight.seats()) {
            var feet = BlockPos.containing(seat.x(), seat.y(), seat.z());
            assertTrue(built.contains(feet.below()), "座位下方无甲板 " + feet);
            assertFalse(built.contains(feet) || built.contains(feet.above()), "座位被机身占据 " + feet);
        }
    }

    @Test void publicStorageAndCraftingAreRealBlocksAccessibleFromTheCabin() {
        assertTrue(Airframe.parts().contains(new Airframe.Part("barrel", -1, 0, -3)));
        assertTrue(Airframe.parts().contains(new Airframe.Part("crafting_table", 1, 0, -3)));
        assertFalse(occupied(-1, .5, -2));
        assertFalse(occupied(1, .5, -2));
    }

    @Test void threePlanksBesideTheDoorJoinButAnUnattachedPlankStaysBehind() {
        var built = new HashSet<BlockPos>();
        for (var p : Airframe.parts()) built.add(new BlockPos(p.x(), p.y(), p.z()));
        for (int x = -3; x >= -5; x--) built.add(new BlockPos(x, -1, -1));
        var loose = new BlockPos(-7, -1, -1);
        built.add(loose);
        var joined = Assembly.connected(built);
        assertTrue(joined.contains(new BlockPos(-5, -1, -1)));
        assertFalse(joined.contains(loose));
        assertEquals(Airframe.parts().size() + 3, joined.size());
    }

    @Test void rotorStaysWithinGateClearance() {
        assertTrue(occupied(0, 1.5, -9.3), "尾梁不可辨");
        for (int side : new int[]{-1, 1}) {
            for (int r = 1; r <= 7; r++)
                assertTrue(occupied(side * r, 4.3, 0) && occupied(0, 4.3, side * r), "桨叶缺格");
        }
        for (var p : Airframe.parts())
            if (p.y() == 4)
                assertTrue(Math.hypot(Math.abs(p.x()) + .5, Math.abs(p.z()) + .5) <= 7.9,
                        "旋翼扫出预留半径");
    }

    @Test void doorsAndCabinViewsRemainOpen() {
        for (int x = -2; x <= 2; x++) {
            for (int z = -3; z <= 3; z++) assertTrue(occupied(x, -.05, z), "脚下无甲板");
            for (int z = -1; z <= 1; z++)
                assertTrue(!occupied(x, .1, z) && !occupied(x, 1.8, z), "舱门被挡");
        }
        for (double d = 0; d < 10; d += 0.05) {
            assertFalse(occupied(1, 1.62 - 0.35 * d, 2 + d), "驾驶席前下方");
            assertFalse(occupied(1, 1.62 + 0.32 * d, 2 + d), "驾驶席看不到门洞上沿");
            assertFalse(occupied(1 - .5 * d, 1.62 - .55 * d, 2 + d), "挡住右下方的停机坪");
            assertFalse(occupied(-2 - d, 1.62 - 2 * d, 2), "副驾侧下方");
        }
    }

    @Test void crewAtDoorEdgeCanSeeLadderFoot() {
        for (double t = 0; t < 1; t += 0.002)
            assertFalse(occupied(-2.5 - .1 * t, 1.62 - 9.62 * t, 0), "舱门边沿遮住梯脚");
    }

    private static boolean occupied(double x, double y, double z) {
        return Airframe.parts().stream().anyMatch(p ->
            Math.abs(p.x() - x) < .5 && y >= p.y() && y < p.y() + 1 && Math.abs(p.z() - z) < .5);
    }
}
