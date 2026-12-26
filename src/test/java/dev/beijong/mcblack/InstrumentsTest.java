package dev.beijong.mcblack;

public final class InstrumentsTest {
    public static void main(String[] args) {
        String cruise = Instruments.hud(76, 7, 90, "地狱门");
        require(cruise.contains("→") && cruise.contains("地狱门") && cruise.contains("油 76%")
                && cruise.contains("7/7") && !cruise.contains("差"), cruise);
        require(Instruments.hud(88, 7, -45, "末地门").contains("↖"), "左前");
        require(Instruments.hud(30, 7, 360, "返航").contains("↑"), "正前");
        require(Instruments.hud(30, 7, -180, "返航").contains("↓"), "正后");
        String low = Instruments.hud(20, 6, 10, "末地门");
        require(low.contains("§c低油 20%") && low.contains("6/7") && low.contains("还差1人"), low);
        require(!Instruments.hud(21, 7, 0, "地狱门").contains("低油"), "告警偏早");
        require(Instruments.hud(0, 5, 0, "地狱门").contains("断油"), "断油未报");
    }

    private static void require(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
    }
}
