package dev.beijong.mcblack;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class InstrumentsTest {
    @Test void destinationRelativeToNose() {
        String cruise = Instruments.hud(76, 7, 90, "地狱门");
        assertTrue(cruise.contains("→") && cruise.contains("地狱门") && cruise.contains("油 76%")
                && cruise.contains("7/7") && !cruise.contains("差"), cruise);
        assertTrue(Instruments.hud(88, 7, -45, "末地门").contains("↖"), "左前");
        assertTrue(Instruments.hud(30, 7, 360, "返航").contains("↑"), "正前");
        assertTrue(Instruments.hud(30, 7, -180, "返航").contains("↓"), "正后");
    }

    @Test void missingCrewAndLowFuelCanAppearTogether() {
        String low = Instruments.hud(20, 6, 10, "末地门");
        assertTrue(low.contains("§c低油 20%") && low.contains("6/7") && low.contains("还差1人"), low);
        assertTrue(!Instruments.hud(21, 7, 0, "地狱门").contains("低油"), "告警偏早");
        assertTrue(Instruments.hud(0, 5, 0, "地狱门").contains("断油"), "断油未报");
    }

}
