package dev.beijong.mcblack;

import java.util.ArrayList;
import java.util.List;

/** 原创救援机。尺寸以方块计，地板上表面中心为原点，+Z 朝机头，-X 为副驾侧。 */
public final class Airframe {
    public record Part(String block, double x, double y, double z,
                       double sx, double sy, double sz, boolean rotor) {}

    private static final List<Part> PARTS = build();

    public static List<Part> parts() {
        return PARTS;
    }

    private static List<Part> build() {
        var parts = new ArrayList<Part>();
        String red = "red_concrete", white = "white_concrete", dark = "gray_concrete";
        String black = "black_concrete", amber = "yellow_concrete", light = "sea_lantern";

        // 甲板与腹部。两条滑橇退到舱门内侧，给梯口和外伸平台让出位置。
        parts.add(new Part(dark, 0, -.12, 0, 5, .24, 7, false));
        parts.add(new Part(red, 0, -.39, 0, 4.65, .30, 6.7, false));
        for (int side : new int[]{-1, 1}) {
            parts.add(new Part(black, side * 1.75, -.90, 0, .22, .20, 7.2, false));
            for (int end : new int[]{-1, 1})
                parts.add(new Part(dark, side * 1.75, -.67, end * 2.25, .24, .26, .32, false));
            for (int end : new int[]{-1, 1})
                parts.add(new Part(amber, side * 2.505, -.12, end * .98, .06, .21, .81, false));
        }

        // 低机鼻和开放的驾驶窗。门柱靠后，副驾可以直接俯视右下方。
        parts.add(new Part(red, 0, .26, 3.42, 4.7, .52, .4, false));
        parts.add(new Part(white, 0, .12, 3.83, 3.8, .68, .42, false));
        parts.add(new Part(dark, 0, .53, 3.33, 4.55, .10, .52, false));
        for (int side : new int[]{-1, 1}) {
            parts.add(new Part(light, side * 1.25, .13, 4.06, .6, .22, .06, false));
            parts.add(new Part(dark, side * 2.22, 1.51, 3.4, .19, 2, .2, false));
            parts.add(new Part(red, side * 2.39, 1.25, 1.47, .22, 2.5, .20, false));
            parts.add(new Part(red, side * 2.39, 1.25, -2.44, .22, 2.5, 2.12, false));
            parts.add(new Part(white, side * 2.51, 1.25, -2.44, .04, .45, 2.1, false));
        }
        parts.add(new Part(white, 0, 1.25, -3.38, 4.56, 2.5, .24, false));
        parts.add(new Part(white, 0, 2.62, 0, 5, .24, 7, false));

        // 三段收窄的尾梁、水平尾翼与高位尾灯。
        parts.add(new Part(red, 0, 1.43, -4.08, 3.5, 1.95, 1.16, false));
        parts.add(new Part(white, 0, 1.61, -5.18, 2.1, 1.3, 1.04, false));
        parts.add(new Part(red, 0, 1.82, -7.7, .98, .75, 4, false));
        parts.add(new Part(white, 0, 1.81, -7.55, 1, .8, .46, false));
        parts.add(new Part(dark, 0, 1.28, -8.74, 3.4, .24, .95, false));
        parts.add(new Part(red, 0, 2.26, -9.62, .55, 2.72, 1.16, false));
        parts.add(new Part(white, 0, 3.83, -9.62, .6, .42, 1.16, false));
        parts.add(new Part(light, 0, 4.14, -9.76, .31, .2, .38, false));

        // 双侧发动机，机顶红色脊线和梯口两端的黄色挂点。
        for (int side : new int[]{-1, 1}) {
            parts.add(new Part(dark, side * 1.11, 3, -.8, .92, .52, 3.8, false));
            parts.add(new Part(black, side * 1.11, 3, -2.84, .7, .38, .28, false));
            parts.add(new Part(white, side * 1.11, 3, 1.19, .81, .46, .18, false));
            parts.add(new Part(amber, -2.6, -.10, side * .42, .13, .22, .17, false));
        }
        parts.add(new Part(red, 0, 3.08, -.35, 1.29, .68, 4.55, false));
        parts.add(new Part(black, 0, 3.8, 0, .34, .76, .34, false));

        // 桨尖双色条勾出扫掠范围。四臂各自以中心计，所有随动件绕同一根轴旋转。
        parts.add(new Part(dark, 0, 4.3, 0, .92, .24, .92, true));
        parts.add(new Part(amber, 0, 4.51, 0, .62, .18, .62, true));
        for (int side : new int[]{-1, 1}) {
            parts.add(new Part(black, side * 3.65, 4.3, 0, 6.38, .16, .47, true));
            parts.add(new Part(white, side * 6.97, 4.3, 0, .26, .16, .47, true));
            parts.add(new Part(amber, side * 7.48, 4.3, 0, .76, .16, .47, true));
            parts.add(new Part(black, 0, 4.3, side * 3.65, .47, .16, 6.38, true));
            parts.add(new Part(white, 0, 4.3, side * 6.97, .47, .16, .26, true));
            parts.add(new Part(amber, 0, 4.3, side * 7.48, .47, .16, .76, true));
        }
        return List.copyOf(parts);
    }
}
