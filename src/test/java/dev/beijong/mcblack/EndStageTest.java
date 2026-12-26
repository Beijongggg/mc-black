package dev.beijong.mcblack;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class EndStageTest {
    @Test void stopAtTheOutpostThenFindTheIslandAndItsReturnPortal() {
        var f = new Flight();
        f.relocate(GateRoute.END.exit);
        assertTrue(EndStage.hud(f, "飞行", false).contains("↑ 整备台"));
        f.relocate(new Flight.Point(35.5, 90, .5));
        assertTrue(EndStage.hud(f, "飞行", false).contains("→ 末影龙"));
        assertTrue(EndStage.hud(f, "飞行", true).contains("→ 中央返回门"));
        f.relocate(new Flight.Point(-15.5, 75, .5));
        assertTrue(EndStage.hud(f, "飞行", true).contains("← 中央返回门"));
    }
}
