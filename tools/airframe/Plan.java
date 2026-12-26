package preview;

import dev.beijong.mcblack.Airframe;
import dev.beijong.mcblack.Flight;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/** Six plan views of the starter blocks, at a common origin and scale. */
public final class Plan {
    private static final int CELL = 27;
    private static final Color PAPER = new Color(0xf0f3ed), CYAN = new Color(0x78d9ce);

    public static void main(String[] args) throws IOException {
        var image = new BufferedImage(1920, 1380, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0x102027));
        g.fillRect(0, 0, 1920, 1380);
        label(g, "七人救援机   /   分层施工图", 60, 76, 40, PAPER);
        label(g, "机头朝上  +Z      左舷  +X      每格一个方块，靠面连接。十字线交点对准磁石。", 60, 128, 23, CYAN);
        String[] titles = {"甲板与磁石", "舱门与机尾", "尾梁与立柱", "机顶与尾翼", "旋翼基座", "桨毂与四臂"};
        for (int i = 0; i < 6; i++) {
            int left = 54 + i % 3 * 475, top = 210 + i / 3 * 595;
            label(g, "Y " + (i - 1) + "     " + titles[i], left, top - 14, 24, PAPER);
            for (int x = -7; x <= 7; x++) {
                for (int z = -10; z <= 7; z++) {
                    g.setColor(new Color(x == 0 || z == 0 ? 0x376065 : 0x21373f));
                    g.fillRect(left + (7 - x) * CELL, top + (7 - z) * CELL, CELL - 1, CELL - 1);
                }
            }
            for (var part : Airframe.parts()) {
                if (part.y() != i - 1) continue;
                int x = left + (7 - part.x()) * CELL, z = top + (7 - part.z()) * CELL;
                g.setColor(new Color(Preview.material(part.block())));
                g.fillRect(x, z, CELL - 1, CELL - 1);
                if (part.block().equals("barrel")) label(g, "桶", x + 4, z + 20, 17, PAPER);
                if (part.block().equals("redstone_lamp")) label(g, "灯", x + 4, z + 20, 17, PAPER);
                if (part.block().equals("crafting_table")) label(g, "台", x + 4, z + 20, 17, Color.BLACK);
                if (part.block().equals("lodestone")) label(g, "磁", x + 3, z + 21, 19, PAPER);
                if (part.block().equals("iron_block")) label(g, "铁", x + 3, z + 21, 19, Color.BLACK);
                if (part.block().equals("gray_concrete")) label(g, "灰", x + 5, z + 19, 15, PAPER);
                if (part.block().equals("black_concrete")) label(g, "黑", x + 5, z + 19, 15, PAPER);
            }
        }
        String[] blocks = {"lodestone", "iron_block", "red_concrete", "white_concrete", "gray_concrete",
                "black_concrete", "yellow_concrete", "sea_lantern", "barrel", "crafting_table", "redstone_lamp"};
        String[] names = {"磁石", "铁块", "红色混凝土", "白色混凝土", "灰色混凝土", "黑色混凝土", "黄色混凝土", "海晶灯", "木桶", "工作台", "红石灯"};
        label(g, "初始用料   /   " + Airframe.parts().size() + " 格", 1500, 196, 26, PAPER);
        for (int i = 0; i < blocks.length; i++) {
            String block = blocks[i];
            long count = Airframe.parts().stream().filter(p -> p.block().equals(block)).count();
            int y = 258 + 45 * i;
            g.setColor(new Color(Preview.material(block)));
            g.fillRect(1500, y - 25, 28, 28);
            label(g, names[i], 1550, y, 23, PAPER);
            label(g, String.valueOf(count), 1798, y, 23, CYAN);
        }
        label(g, "装配前看三处", 1500, 792, 26, PAPER);
        String[] hints = {"中央磁石与两枚铁块上下对齐。", "铁块四侧都接上桨叶。", "座位脚下有地板，头顶留两格。", "",
                seat("正驾", Flight.PILOT_SEAT), seat("副驾", Flight.COPILOT_SEAT), "梯口    X  −2     Z    0", "",
                "装配时空手右键中央磁石。", "可在停机坪逐格拆改。"};
        for (int i = 0; i < hints.length; i++) label(g, hints[i], 1500, 852 + 45 * i, 21, CYAN);
        g.dispose();
        ImageIO.write(image, "png", new File(args[0]));
    }

    private static String seat(String name, Flight.Point point) {
        return String.format(java.util.Locale.ROOT, "%s    X  %+.0f     Z  %+.0f", name, point.x(), point.z())
                .replace('-', '−');
    }

    private static void label(Graphics2D g, String text, int x, int y, int size, Color color) {
        g.setFont(new Font("Noto Sans CJK SC", Font.BOLD, size));
        g.setColor(color);
        g.drawString(text, x, y);
    }
}
