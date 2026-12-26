package preview;

import dev.beijong.mcblack.Airframe;
import dev.beijong.mcblack.Flight;
import dev.beijong.mcblack.Instruments;
import static preview.View.*;
import static java.lang.Math.*;

import java.awt.*;
import java.io.IOException;
import java.util.UUID;
import javax.imageio.ImageIO;
import java.io.File;

/** Rehearsal only. Scripted camera, passengers and environment never ship with the mod. */
public final class Preview {
    private final View view = new View();
    private double bank, height, rotor;

    public static void main(String[] args) throws IOException {
        Preview preview = new Preview();
        if (args.length > 0 && !args[0].equals("film")) {
            for (String frame : args) {
                preview.draw(Integer.parseInt(frame) / 30.0);
                ImageIO.write(preview.view.image, "png", new File("build/airframe-" + frame + ".png"));
            }
            return;
        }
        for (int i = 0; i < 630; i++) {
            preview.draw(i / 30.0);
            preview.view.write(System.out);
        }
    }

    private V world(double x, double y, double z) {
        return new V(x, y, z).bank(bank).add(new V(0, height, 0));
    }

    private V eye(Flight.Point seat) {
        return world(seat.x(), seat.y() + 1.62, seat.z());
    }

    static int material(String block) {
        return switch (block) {
            case "red_concrete" -> 0xc93332;
            case "white_concrete" -> 0xe4e6df;
            case "gray_concrete" -> 0x3c424d;
            case "black_concrete" -> 0x171922;
            case "yellow_concrete" -> 0xffb624;
            case "sea_lantern" -> 0xd8fff8;
            case "redstone_lamp" -> 0x955834;
            case "iron_block" -> 0xabb8c4;
            case "barrel" -> 0x916135;
            case "crafting_table" -> 0xd58b48;
            case "lodestone" -> 0x78696f;
            default -> throw new IllegalArgumentException(block);
        };
    }

    private void body() {
        for (var part : Airframe.parts()) {
            int color = material(part.block());
            double spin = part.y() == 4 ? rotor : 0;
            V p = new V(part.x(), part.y() + .5, part.z()).rotatedY(spin);
            V center = world(p.x(), p.y(), p.z());
            view.box(shade(color, .72), center, new V(1, 1, 1), spin, bank);
            view.box(color, center, new V(1.001, .964, .964), spin, bank);
            view.box(color, center, new V(.964, 1.001, .964), spin, bank);
            view.box(color, center, new V(.964, .964, 1.001), spin, bank);
        }
    }

    private void box(int rgb, double x, double y, double z, double sx, double sy, double sz) {
        view.box(rgb, new V(x, y, z), new V(sx, sy, sz), 0, 0);
    }

    private void attached(int rgb, double x, double y, double z, double sx, double sy, double sz) {
        view.box(rgb, world(x, y, z), new V(sx, sy, sz), 0, bank);
    }

    private void helipad() {
        box(0x33454d, 0, -1.2, 0, 120, 2, 120);
        box(0x465961, 0, -.10, 0, 22, .2, 24);
        for (int i = -5; i <= 5; i++) {
            box(0x32444b, 2 * i, .002, 0, .03, .003, 24);
            box(0x32444b, 0, .002, 2 * i, 22, .003, .03);
        }
        for (int s : new int[]{-1, 1}) {
            box(0xe6a047, 9.1 * s, .012, 0, .14, .01, 20.1);
            box(0xe6a047, 0, .012, 10 * s, 18.3, .01, .14);
            box(0xabc5c1, 2.2 * s, .012, 0, .7, .01, 7.8);
            for (int i = -3; i <= 3; i++) {
                box(0x84dde0, s * 10.7, .03, 3.5 * i, .26, .08, .46);
                box(0x25333b, s * 17, 1, i * 5, 4, 3 + (i & 1), 4.55);
                box(0xb38354, s * 17, 2.5 + (i & 1) * .5, i * 5, 4, .09, 4.55);
            }
        }
        box(0xabc5c1, 0, .012, 0, 4, .01, .7);
        // A second pad and a gate provide fixed landmarks for the pilot.
        box(0x536972, 0, -.1, 22, 17, .2, 16);
        for (int s : new int[]{-1, 1}) {
            box(0xedd88d, 6 * s, .012, 22, .27, .02, 12);
            box(0xedd88d, 0, .012, 22 + 6 * s, 12, .02, .27);
            box(0x2c2435, s * 12, 10, 45, 3, 23, 4);
            box(0xe0564a, s * 10.5, 10, 42.9, .4, 20, .5);
        }
        box(0x2c2435, 0, 21, 45, 26, 3, 4);
        box(0xd85753, 0, 19.5, 43, 21, .45, .45);
        for (int i = -9; i <= 9; i++) {
            int h = 3 + (i * i * 13 % 11);
            box(0x456069, i * 6, h * .5, 54, 6, h, 4);
            box(0x5b777c, i * 6, h, 54, 6, .5, 4);
        }
    }

    private void crew(double x, double z, int coat, double stride) {
        for (int s : new int[]{-1, 1}) {
            attached(0x1b2932, x + stride * s * .16, .33, z + s * .14, .24, .66, .22);
            attached(coat, x - stride * s * .13, .98, z + s * .36, .26, .61, .19);
        }
        attached(coat, x, .98, z, .35, .66, .54);
        attached(0xe6efcf, x, .88, z, .37, .11, .55);
        attached(0xd19874, x, 1.55, z, .49, .48, .49);
        attached(0x293841, x - .04, 1.56, z, .53, .13, .51);
        attached(0xffad1c, x, 1.75, z, .54, .17, .54);
    }

    private void cargo(double t) {
        for (int x = -3; x >= -5; x--) {
            attached(0x7a472c, x, -.51, -1, .995, .98, .995);
            for (int i = 0; i < 4; i++)
                attached(i % 2 == 0 ? 0xe6a257 : 0xca8446, x, -.033, -1.37 + i * .25, .985, .066, .233);
        }
        if (t < 15) crew(1, 2, 0x2a85b6, 0);
        if (t < 10.7 || t > 13) crew(-2, 2, 0x29958b, 0);
        crew(1, -2, 0x8897cb, 0);
        crew(-1, -2, 0x90a8d4, 0);
        crew(1, 0, 0xe16a36, 0);
        if (t < 10.7 || (t >= 15 && t < 19)) crew(0, 1, 0x89a047, 0);
        double walk = smooth(t, 8.4, 10.25);
        crew(-1 - 3.3 * walk, -1, 0x12cfca, sin(walk * 8 * PI));
    }

    private static double smooth(double t, double start, double end) {
        double x = max(0, min(1, (t - start) / (end - start)));
        return x * x * (3 - 2 * x);
    }

    private record Sample(double altitude, double angle, double speed, int aboard, int fuel, double bearing) {}
    private final Sample[] path = fly();

    // Reuse actual 20 Hz controls, altitude and rotor state. Bank and rescue interactions are staged.
    private static Sample[] fly() {
        Flight flight = new Flight();
        UUID pilot = new UUID(0, 0), last = new UUID(0, 6);
        flight.board(pilot, Flight.Role.PILOT);
        flight.board(new UUID(0, 1), Flight.Role.COPILOT);
        for (int i = 2; i <= 6; i++) flight.board(new UUID(0, i), Flight.Role.CABIN);
        double floor = flight.position().y();
        var pad = new Flight.Airspace() {
            public boolean clear(Flight.Point p) { return p.y() >= floor; }
            public boolean supported(Flight.Point p) { return p.y() == floor; }
        };
        var path = new Sample[422];
        double angle = 0;
        for (int i = -77; i < path.length; i++) {
            boolean up = i < 0 || (i >= 60 && i <= 148);
            if (i == 214 || i == 380) flight.remove(last);
            if (i == 300) flight.board(last, Flight.Role.CABIN);
            flight.tick(pilot, new Flight.Controls(0, 0, up, i >= 0 && i < 25, 0), pad);
            angle -= toRadians(18) * flight.rotor();
            if (i >= 0) path[i] = new Sample(flight.position().y() - floor + 1, angle,
                    flight.rotor(), flight.aboard(), flight.fuelPercent(), flight.bearing(.5, 45.5));
        }
        if (path[40].altitude != 1 || path[119].altitude <= 1 || path[149].altitude < 8)
            throw new IllegalStateException("落地、加速或起飞结果改变，请复查飞行路径");
        return path;
    }

    private V rung(double distance, double t) {
        double drift = 2.8 + .95 * cos((t - 13) * 2.1);
        return world(-2.6 - drift * pow(distance / 8, 1.5), -distance, 0);
    }

    private void ladder(double t) {
        double deployed = 7.7 * smooth(t, 9.2, 10.9);
        for (double d = 0; d < deployed; d += .1) {
            V p = rung(d, t);
            for (int side : new int[]{-1, 1})
                box(0xf6da8a, p.x(), p.y(), side * .42, .075, .15, .073);
        }
        for (double d = .3; d < deployed; d += .45) {
            V p = rung(d, t);
            boolean last = d + .48 > deployed;
            box(last ? 0xff6f1c : 0xbc8751, p.x(), p.y(), 0, last ? .18 : .042, .078, .96);
        }
    }

    private V target(double t) {
        V foot = rung(7.7, t);
        double rescue = smooth(t, 12.5, 13.8);
        return new V(-13 + 3 * smooth(t, 10.7, 12.3), .05, 5.2 - smooth(t, 10.7, 12.3) * 4)
                .scale(1 - rescue).add(new V(foot.x(), .05, 0).scale(rescue));
    }

    private void beam(double t) {
        V target = target(t);
        V lamp = world(-2.51, 1.5, 3);
        for (int j = 0; j < 32; j++) {
            double a = j * PI / 16, b = (j + 1) * PI / 16;
            V left = target.add(new V(cos(a) * 2.25, 0, sin(a) * 2.25));
            V right = target.add(new V(cos(b) * 2.25, 0, sin(b) * 2.25));
            view.beam(lamp, left, right, .11);
            view.beam(target, left, right, .4);
        }
    }

    private void draw(double t) {
        int i = (int) (t * 20);
        double f = t * 20 - i;
        height = path[i].altitude * (1 - f) + path[i + 1].altitude * f;
        rotor = path[i].angle * (1 - f) + path[i + 1].angle * f;
        bank = .135 * (smooth(t, 8.4, 10.25) - smooth(t, 12, 13));
        if (t < 8.4)
            view.look(new V(-16, 11.6 + height * .7, 8 + 2 * t / 8.4), new V(0, height + 1.2, -1), 43);
        else if (t < 10.7)
            view.look(new V(-13, height + 3, 2.75), new V(-1.8, height + .3, -.5), 40);
        else if (t < 13)
            view.look(eye(Flight.COPILOT_SEAT), target(t), 70);
        else if (t < 15)
            view.look(world(-2.5, 1.62, .45), new V(-5, .2, 0), 65);
        else
            view.look(eye(Flight.PILOT_SEAT), new V(0, height - 6, 45), 70);
        helipad();
        double shadowX = height * .32;
        view.shadow(shadowX - 2.5, -3.6, 5.25, 7.2, .46 - height * .019);
        view.shadow(shadowX - 5.5, -1.5, 3, 1, .36);
        view.shadow(shadowX - .55, -10.5, 1.1, 6.9, .34);
        body();
        cargo(t);
        ladder(t);
        if (t >= 10.7 && t < 15) {
            double x = -10 + 5 * smooth(t, 12.5, 13.8);
            box(0xe65b27, x, .96, 1, .54, .78, .58);
            box(0x1c2937, x, .34, 1, .44, .68, .48);
            box(0xfeba31, x, 1.54, 1, .55, .55, .55);
            beam(t);
        }
        labels(t, path[i]);
    }

    private void labels(double t, Sample state) {
        Graphics2D g = view.image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Font font = new Font("Noto Sans CJK SC", Font.BOLD, 24);
        String shot = t < 1 ? "斜上方   /   降落" : t < 3 ? "斜上方   /   落稳怠速"
                : t < 6 ? "斜上方   /   起飞加速" : t < 8.4 ? "斜上方   /   离地悬停"
                : t < 10.7 ? "侧门   /   走上外伸平台" : t < 13 ? "副驾   /   向侧下方扫灯"
                : t < 15 ? "舱门   /   俯视梯脚" : t < 17 ? "驾驶席   /   正常飞行"
                : t < 19 ? "驾驶席   /   低油警报" : "驾驶席   /   过门缺员";
        g.setFont(font);
        g.setColor(new Color(13, 22, 29, 222));
        g.fillRect(27, 24, g.getFontMetrics().stringWidth(shot) + 40, 54);
        g.setColor(new Color(0xf4b938));
        g.fillRect(27, 24, 6, 54);
        g.setColor(Color.WHITE);
        g.drawString(shot, 50, 60);

        String stamp = "方块预演    /    初装 " + Airframe.parts().size() + " 格";
        g.setFont(font.deriveFont(18f));
        int x = W - 30 - g.getFontMetrics().stringWidth(stamp);
        g.setColor(new Color(13, 22, 29, 215));
        g.fillRect(x - 15, 24, W - x, 42);
        g.setColor(new Color(0xb9e6ee));
        g.drawString(stamp, x, 52);
        if (t < 8.4) {
            String value = String.format(java.util.Locale.ROOT, "旋翼  %3.0f%%     离地  %.1f 格",
                    state.speed * 100, max(0, state.altitude - 1));
            g.setColor(new Color(13, 22, 29, 195));
            g.fillRect(27, H - 70, 260, 42);
            g.setColor(new Color(0xe2ecef));
            g.drawString(value, 44, H - 42);
        } else if (t >= 15) {
            // Low fuel is a separate fixture. The pointer and missing-player count come from Flight.
            int fuel = t >= 17 && t < 19 ? 18 : state.fuel;
            String hud = Instruments.hud(fuel, state.aboard, state.bearing, "地狱门");
            g.setFont(font.deriveFont(28f));
            int width = g.getFontMetrics().stringWidth(hud.replaceAll("§.", ""));
            int left = (W - width) / 2;
            g.setColor(new Color(8, 15, 21, 226));
            g.fillRect(left - 22, H - 92, width + 44, 54);
            for (String segment : hud.split("§")) {
                if (segment.isEmpty()) continue;
                g.setColor(new Color(switch (segment.charAt(0)) {
                    case 'a' -> 0x55ff55;
                    case 'b' -> 0x55ffff;
                    case 'c' -> 0xff5555;
                    case 'e' -> 0xffff55;
                    default -> 0xffffff;
                }));
                g.drawString(segment.substring(1), left, H - 54);
                left += g.getFontMetrics().stringWidth(segment.substring(1));
            }
        }
        g.setColor(new Color(0xf6b23c));
        g.fillRect(0, H - 4, (int) (W * t / 21), 4);
        g.dispose();
    }
}
