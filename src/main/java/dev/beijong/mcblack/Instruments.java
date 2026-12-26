package dev.beijong.mcblack;

public final class Instruments {
    /** 相对机头的目标方位，正角向右。 */
    public static String hud(int fuelPercent, int aboard, double bearing, String phase) {
        char arrow = "↑↗→↘↓↙←↖".charAt(Math.floorMod(Math.round(bearing / 45), 8));
        String fuel = fuelPercent <= 0 ? "§c断油" : fuelPercent <= 20 ? "§c低油" : "§a油";
        String missing = aboard < 7 ? " §e还差" + (7 - aboard) + "人" : "";
        return "§b" + arrow + " " + phase + missing + "   " + fuel + " " + fuelPercent
                + "%   §f登机 " + aboard + "/7";
    }
}
