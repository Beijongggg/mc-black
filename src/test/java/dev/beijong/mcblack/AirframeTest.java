package dev.beijong.mcblack;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class AirframeTest {
    record Cell(int x, int y, int z) {}

    @Test void prebuiltBlocksJoinTheControllerByFaces() {
        var parts = Airframe.parts();
        assertTrue(parts.contains(new Airframe.Part("lodestone", 0, -1, 0)));
        assertTrue(parts.contains(new Airframe.Part("iron_block", 0, 4, 0)));
        assertTrue(parts.size() <= 240);
        var unseen = new HashSet<Cell>();
        for (var p : parts) {
            assertTrue(unseen.add(new Cell(p.x(), p.y(), p.z())), "两个方块不能占同一格");
            assertTrue(p.y() >= -1 && p.y() <= 4 && Math.abs(p.x()) <= 10 && Math.abs(p.z()) <= 12);
        }
        var queue = new ArrayDeque<Cell>();
        queue.add(new Cell(0, -1, 0));
        while (!queue.isEmpty()) {
            var c = queue.remove();
            if (!unseen.remove(c)) continue;
            for (int sign : new int[]{-1, 1}) {
                queue.add(new Cell(c.x + sign, c.y, c.z));
                queue.add(new Cell(c.x, c.y + sign, c.z));
                queue.add(new Cell(c.x, c.y, c.z + sign));
            }
        }
        assertTrue(unseen.isEmpty(), "装配会遗漏 " + unseen);
    }

    @Test void sevenCrewFitBeforeAndAfterTakingTheControls() {
        Flight flight = new Flight();
        for (int n = 0; n < 7; n++) assertTrue(flight.board(new UUID(0, n), Flight.Role.CABIN));
        checkStandingRoom(flight);
        assertTrue(flight.board(new UUID(0, 0), Flight.Role.PILOT));
        assertTrue(flight.board(new UUID(0, 1), Flight.Role.COPILOT));
        checkStandingRoom(flight);
    }

    private static void checkStandingRoom(Flight flight) {
        assertEquals(7, new HashSet<>(flight.crew().values()).size(), "七人站位重叠");
        for (var seat : flight.crew().values()) {
            assertTrue(occupied(seat.x(), seat.y() - .05, seat.z()), "脚下无甲板 " + seat);
            assertFalse(occupied(seat.x(), seat.y() + .1, seat.z()), "腿部穿入机身 " + seat);
            assertFalse(occupied(seat.x(), seat.y() + 1.62, seat.z()), "视线埋入机身 " + seat);
        }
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

    @Test void copilotCanFollowTheSpotlightAsItSwingsTowardTheLadder() {
        Flight flight = new Flight();
        var id = new UUID(0, 1);
        assertTrue(flight.board(id, Flight.Role.COPILOT));
        var seat = flight.crew().get(id);
        // 预演约 12.97 秒，光斑正从街沿向梯脚收近。取相对甲板的位置。
        for (double t = 0; t < 1; t += .002) {
            assertFalse(occupied(seat.x() * (1 - t) - 8.75 * t,
                    (seat.y() + 1.62) * (1 - t) - 8.5 * t,
                    seat.z() * (1 - t) + .85 * t), "副驾侧窗下沿遮住光斑中心");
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
