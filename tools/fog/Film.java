package dev.beijong.mcblack;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.File;
import java.util.ArrayList;
import java.util.Locale;
import javax.imageio.ImageIO;
import static dev.beijong.mcblack.Raster.P;

/** Continuous 20 Hz editorial rehearsal. Arguments select individual PNG proof frames. */
public final class Film {
    private static final P LAMP = new P(.35,12.85,-.6);
    private static final P ANCHOR = new P(-1.65,14,0);
    private static final P LADDER = new P(-1.65,0,0);
    private static final P STREET = new P(2.6,0,11);
    private static final P RIDGE = new P(1,2,22);
    private static final P ALLEY = new P(-12.6,0,7);
    private static final Color GOLD = new Color(0xffbd65);
    private static final Color PALE = new Color(0xdbe6ee);
    private static final Color MUTED = new Color(0x889bab);
    private static final Font FONT = new Font("Noto Sans CJK SC", Font.PLAIN, 18);

    private final Street street = new Street();
    private final FogField field = new FogField();
    private double t;
    private P blue;
    private P target;
    private boolean normalSeat;

    private static double ramp(double start, double end, double t) {
        double k = Math.clamp((t-start)/(end-start),0,1);
        return k*k*(3-2*k);
    }

    private void advance(int tick) {
        t = tick/20.;
        target = LADDER.mix(STREET, ramp(7.1,8.55,t))
                .mix(RIDGE, ramp(9.45,10.65,t))
                .mix(ALLEY, ramp(11.1,12.5,t))
                .mix(LADDER, ramp(13.6,14.75,t));
        var axis = target.sub(LAMP);
        var beam = t < 4.4 || t >= 15.35 ? null : new BlackTide.Beam(
                LAMP.x(),LAMP.y(),LAMP.z(),axis.x(),axis.y(),axis.z());
        var tide = new BlackTide(tick, -14 + t*10, -.1 + 7.7*ramp(0,4.7,t) + .028*t);
        field.receive(tide,beam);
        blue = STREET.add(new P(0,0,-7.5*ramp(8.7,15.8,t)));
    }

    private P rung(double fraction) {
        double swing = 1.96 * Math.sin((t-6.25)*2.25) * Math.exp(-.18*Math.max(t-5.4,0));
        double bend = Math.pow(fraction,1.6);
        return ANCHOR.add(new P(swing*bend, -13.54*fraction+.12*swing*swing*bend,
                .42*Math.sin(2*t-.9*fraction)*bend));
    }

    private void actors() {
        street.crowd(field,t);
        street.helicopter(ANCHOR,t);
        for (int i=0; i<=27; i++) {
            var a = rung(i/27.);
            var half = new P(.5,0,0);
            street.rod(a.sub(half),a.add(half),.105,i%4==3 ? 0xffcb55 : 0xc7b178);
            if (i>0) {
                var b = rung((i-1)/27.);
                street.rod(a.sub(half),b.sub(half),.08,0xead9a3);
                street.rod(a.add(half),b.add(half),.08,0xead9a3);
            }
        }
        P step = rung(1-.87*ramp(6.25,15.4,t)).add(new P(0,-.36,.34));
        P runner = new P(-3.7,0,.9).mix(LADDER.add(new P(0,.04,.34)),ramp(3.7,6.2,t));
        street.teammate(runner.mix(step,ramp(6.05,6.25,t)),0xde492c,t,t>=6.2);
        street.teammate(blue,0x38c1d6,t,false);
    }

    private BufferedImage view(boolean ground) {
        double approach = ramp(1.3,4.4,t);
        P eye, aim;
        double focal;
        if (ground) {
            double follow = ramp(7.6,9.7,t);
            eye = new P(2.65,1.62,-3.75).mix(new P(2.1,1.64,-.5),follow)
                    .mix(new P(2.65,1.62,-3.75),ramp(11.5,14.6,t));
            var close = rung(1).add(new P(0,1.25,0));
            aim = new P(0,2.8,9).mix(close,ramp(2.5,4.55,t))
                    .mix(new P(-1.6,3,0),ramp(6.3,7.6,t))
                    .mix(target.add(new P(0,1.8,0)),follow);
            focal = 347;
        } else {
            double exit = ramp(14.75,16.45,t);
            var seat = Flight.COPILOT_SEAT;
            double x = normalSeat ? seat.x() : BlackTide.Beam.LEAN_X;
            P copilot = ANCHOR.add(new P(seat.z(),seat.y()+1.62,-2.6-x));
            eye = new P(16,29,20).mix(copilot,approach).mix(new P(3.6,16.3,1.1),exit);
            aim = new P(-2,7,4).mix(copilot.add(target.sub(LAMP)),approach).mix(LADDER.add(new P(0,0,2)),exit);
            focal = 536 + 77*approach;
        }
        var camera = new Raster(ground?490:888,678,eye,aim,focal);
        camera.solids(street.scenery);
        camera.solids(street.actors);
        var effects = new ArrayList<>(FogMesh.capture(field,street,eye.x(),eye.y(),eye.z()));
        effects.addAll(street.wakes);
        camera.translucent(effects);
        return camera.image;
    }

    private static void label(Graphics2D g, Color color, int size, int x, int y, String text) {
        g.setColor(color);
        g.setFont(FONT.deriveFont((float)size));
        g.drawString(text,x,y);
    }

    private String phase() {
        if (t<4.4) return "黑雾追上街面，翻过仓库和树冠";
        if (t<6.25) return "探照灯照住梯脚，等绳梯摆回来";
        if (t<7.1) return "红衣队员抓梯";
        if (t<9.45) return "副驾转向街口，梯脚开始回雾";
        if (t<11.1) return "光束抬高，远坡仍有追兵";
        if (t<13.6) return "扫过仓库墙面，邻街也挤满追兵";
        if (t<15.35) return "光束回到梯脚";
        return "关灯，雾从四周重新合拢";
    }

    private void status(Graphics2D g, int left, String label, P person) {
        double x=person.x(), y=person.y()+1, z=person.z();
        boolean clear = field.opening(street,x,y,z)>.01;
        boolean lit = field.beam()!=null && field.beam().lit(street,x,y,z);
        String state = field.tide().height(x,z)<y ? "雾未到" : lit ? "光照中" : clear ? "合拢中" : "雾中";
        label(g, MUTED,17,left,789,label);
        label(g, lit || clear ? GOLD : PALE,17,left+92,789,state);
    }

    private BufferedImage compose(int tick) {
        actors();
        var out = new BufferedImage(1440,810,BufferedImage.TYPE_INT_RGB);
        var g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0x0c131c));
        g.fillRect(0,0,1440,810);
        g.drawImage(view(false),24,69,null);
        g.drawImage(view(true),926,69,null);
        label(g,GOLD,26,24,45,"黑雾逃生");
        label(g,PALE,22,159,44,"扫灯接应");
        label(g,MUTED,17,329,42,t<4.4 || t>=14.75?"A   /   空中":
                normalSeat ? "A   /   副驾 · 原座位" : "A   /   副驾 · 探身");
        label(g,MUTED,17,926,42,"B   /   地面");
        label(g,MUTED,16,1200,42,"双机位预演    ·    非实机录像");
        g.setColor(new Color(0x263642));
        g.fillRect(24,747,1392,3);
        g.setColor(GOLD);
        g.fillRect(24,747,(int)(1392*tick/359.),3);
        label(g,GOLD,21,24,789,String.format(Locale.ROOT,"%02d.%02d s",tick/20,(tick%20)*5));
        label(g,PALE,21,152,789,phase());
        label(g,MUTED,17,830,789,"探照灯");
        label(g,field.beam()==null?MUTED:GOLD,17,906,789,field.beam()==null?"关闭":"开启");
        status(g,1020,"梯脚",LADDER);
        status(g,1220,"蓝衣队员",blue);
        g.dispose();
        return out;
    }

    public static void main(String[] frames) throws Exception {
        var film = new Film();
        var selected = new java.util.HashSet<Integer>();
        for (String frame : frames) selected.add(Integer.parseInt(frame));
        byte[] pixels = new byte[1440*810*3];
        for (int tick=0; tick<360; tick++) {
            film.advance(tick);
            if (!selected.isEmpty() && !selected.contains(tick)) continue;
            var image = film.compose(tick);
            if (selected.isEmpty() && tick==108) {
                ImageIO.write(image, "png", new File("build/rehearsal/seat-after.png"));
                film.normalSeat = true;
                ImageIO.write(film.compose(tick), "png", new File("build/rehearsal/seat-before.png"));
                film.normalSeat = false;
            }
            if (!selected.isEmpty()) {
                ImageIO.write(image, "png", new File("build/rehearsal/frame-" + tick + ".png"));
                continue;
            }
            int n=0;
            for (int pixel : ((DataBufferInt)image.getRaster().getDataBuffer()).getData()) {
                pixels[n++]=(byte)(pixel>>>16);
                pixels[n++]=(byte)(pixel>>>8);
                pixels[n++]=(byte)pixel;
            }
            System.out.write(pixels);
        }
    }
}
