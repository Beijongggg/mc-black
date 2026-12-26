package dev.beijong.mcblack;

import java.util.ArrayList;
import java.util.List;

/**
 * 停机坪的初始施工图。每格为一个普通世界方块，起飞时以现场实际装配为准。
 * X 正向朝左，Z 正向朝机头，Y 为方块底面相对甲板的高度。
 */
public final class Airframe {
    public record Part(String block, int x, int y, int z) {}

    private static final List<Part> STARTER = build();

    public static List<Part> parts() {
        return STARTER;
    }

    private static List<Part> build() {
        var parts = new ArrayList<Part>();
        // 每行沿 X 轴居中，从机尾向机头逐行搭建。M 为甲板中心磁石。
        layer(parts, -1, -3,
                "RRRRR", "RDDDR", "YDDDY", "DDMDD", "YDDDY", "WDDDW", "RRRRR", "LRL");
        // 三格宽的侧门，两格高的通道。副驾与前风挡位置留空。
        layer(parts, 0, -10, "R");
        layer(parts, 0, -3, "RCWTR", "R...R");
        layer(parts, 0, 3, "R...R");
        layer(parts, 1, -10,
                "R", "WWRWW", "R", "W", "R", "RRR", "RRR", "WWWWW", "W...W");
        layer(parts, 1, 3, "S...D");
        layer(parts, 2, -10, "W");
        layer(parts, 2, -3,
                "RRRRR", "WRRRW", "WRRRW", "WWRWW", "WWRWW", "WWWWW", "W...W");
        layer(parts, 3, -10, "L");
        layer(parts, 3, -2, "B.B", "DRD", "DID");

        // 铁块桨毂与四臂均可被玩家逐格检查或重建。
        layer(parts, 4, 0, "YWBBBBBIBBBBBWY");
        for (int z = 1; z <= 7; z++) {
            String block = z == 7 ? "Y" : z == 6 ? "W" : "B";
            layer(parts, 4, z, block);
            layer(parts, 4, -z, block);
        }
        return List.copyOf(parts);
    }

    private static void layer(List<Part> parts, int y, int firstZ, String... rows) {
        int z = firstZ;
        for (String row : rows) {
            for (int i = 0; i < row.length(); i++) {
                char material = row.charAt(i);
                if (material == '.') continue;
                String block = switch (material) {
                    case 'C' -> "barrel";
                    case 'T' -> "crafting_table";
                    case 'M' -> "lodestone";
                    case 'I' -> "iron_block";
                    case 'R' -> "red_concrete";
                    case 'W' -> "white_concrete";
                    case 'Y' -> "yellow_concrete";
                    case 'D' -> "gray_concrete";
                    case 'B' -> "black_concrete";
                    case 'L' -> "sea_lantern";
                    case 'S' -> "redstone_lamp";
                    default -> throw new IllegalArgumentException(row);
                };
                parts.add(new Part(block, i - row.length() / 2, y, z));
            }
            z++;
        }
    }
}
