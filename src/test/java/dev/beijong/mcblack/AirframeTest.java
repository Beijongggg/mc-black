package dev.beijong.mcblack;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class AirframeTest {
    @Test void rotorStaysWithinGateClearance() {
        assertTrue(Airframe.parts().size() <= 60, "展示实体数量超出单机预算");
        assertTrue(occupied(0, 2, -9.3), "尾梁不可辨");
        for (int side : new int[]{-1, 1}) {
            assertTrue(occupied(side * 7.6, 4.3, 0) && occupied(0, 4.3, side * 7.6), "看不清四片桨尖");
        }
        for (var part : Airframe.parts()) {
            if (part.rotor()) {
                assertTrue(part.y() - part.sy() / 2 > 4, "旋翼切入机身");
                assertTrue(Math.hypot(Math.abs(part.x()) + part.sx() / 2,
                    Math.abs(part.z()) + part.sz() / 2) <= 7.9, "旋翼扫出预留半径");
            }
        }
    }

    @Test void doorsAndCabinViewsRemainOpen() {
        // 机舱两侧都能走到舱门，副驾朝右下和正驾朝前能看到落点。
        for (double x = -3; x <= 3; x += 0.25)
            for (double z = -1.25; z <= 1.25; z += 0.25) {
                assertTrue(!occupied(x, 0.1, z) && !occupied(x, 1.8, z), "舱门被挡");
                if (Math.abs(x) < 2.5) assertTrue(occupied(x, -0.05, z), "脚下无甲板");
            }
        for (double d = 0; d < 10; d += 0.05) {
            assertTrue(!occupied(1, 1.62 - 0.35 * d, 2 + d), "驾驶席前下方");
            assertTrue(!occupied(-1 - d, 1.62 - 0.7 * d, 2), "副驾侧下方");
        }
    }

    @Test void crewAtDoorEdgeCanSeeLadderFoot() {
        for (double t = 0; t < 1; t += 0.002) {
            assertTrue(!occupied(-2.5 - .1 * t, 1.62 - 9.62 * t, 0), "舱门边沿遮住梯脚");
        }
    }

    private static boolean occupied(double x, double y, double z) {
        return Airframe.parts().stream().anyMatch(p ->
            Math.abs(p.x() - x) < p.sx() / 2 && Math.abs(p.y() - y) < p.sy() / 2
            && Math.abs(p.z() - z) < p.sz() / 2);
    }

}
