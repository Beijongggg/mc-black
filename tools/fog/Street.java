package dev.beijong.mcblack;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static dev.beijong.mcblack.Raster.*;
import static dev.beijong.mcblack.FogMesh.*;

/** Staging geometry only. The client traces actual level blocks and observes actual zombie entities. */
final class Street implements BlackTide.Scene {
    static final P UP = new P(0,1,0);
    final List<Quad> scenery = new ArrayList<>();
    final List<Quad> actors = new ArrayList<>();
    final List<Quad> wakes = new ArrayList<>();
    private final List<Block> colliders = new ArrayList<>();
    private final Random rng = new Random(18);

    private record Block(double x0,double y0,double z0,double x1,double y1,double z1) {
        double first(double x, double y, double z, double dx, double dy, double dz) {
            double a = (x0-x)*dx, b = (x1-x)*dx, c = (y0-y)*dy, d = (y1-y)*dy;
            double near = Math.max(Math.min(a,b), Math.min(c,d));
            double far = Math.min(Math.max(a,b), Math.max(c,d));
            if (near > far || far < 0 || near > 1) return 2;
            a = (z0-z)*dz; b = (z1-z)*dz;
            near = Math.max(near,Math.min(a,b));
            far = Math.min(far,Math.max(a,b));
            return near <= far && near > 0 ? near : 2;
        }
    }

    @Override public BlackTide.Hit trace(BlackTide.Beam beam, double x, double y, double z) {
        double ax = beam.x(), ay = beam.y(), az = beam.z();
        double dx = x-ax, dy = y-ay, dz = z-az;
        double invX = dx == 0 ? 1e12 : 1/dx;
        double invY = dy == 0 ? 1e12 : 1/dy;
        double invZ = dz == 0 ? 1e12 : 1/dz;
        double t = 2;
        for (var wall : colliders) t = Math.min(t, wall.first(ax,ay,az,invX,invY,invZ));
        return t > 1 ? null : new BlackTide.Hit(ax+dx*t, ay+dy*t, az+dz*t);
    }

    private static void face(List<Quad> out, P a, P b, P c, P d, int rgb) {
        out.add(new Quad(a.vertex(rgb),b.vertex(rgb),c.vertex(rgb),d.vertex(rgb)));
    }

    private static void solid(List<Quad> out, P base, P u, P v, P w, int rgb) {
        P a = base.sub(u).sub(v), b = base.add(u).sub(v), c = base.add(u).add(v), d = base.sub(u).add(v);
        P e = a.add(w), f = b.add(w), g = c.add(w), h = d.add(w);
        face(out,e,f,g,h,rgb);
        face(out,a,b,f,e,shade(rgb,.84));
        face(out,b,c,g,f,shade(rgb,.57));
        face(out,c,d,h,g,shade(rgb,.49));
        face(out,d,a,e,h,shade(rgb,.72));
        face(out,d,c,b,a,shade(rgb,.35));
    }

    private static void box(List<Quad> out, double x, double y, double z, double w, double h, double l, int rgb) {
        solid(out, new P(x,y,z), new P(.5*w,0,0), new P(0,0,.5*l), UP.times(h), rgb);
    }

    private void block(double x, double y, double z, double w, double h, double l, int rgb) {
        box(scenery,x,y,z,w,h,l,rgb);
        colliders.add(new Block(x-w/2,y,z-l/2,x+w/2,y+h,z+l/2));
    }

    private void prop(double x, double y, double z, double w, double h, double l, int rgb) {
        box(scenery,x,y,z,w,h,l,rgb);
    }

    private void warehouse(double x, double z, double w, double h, double l, int brick) {
        block(x,0,z,w,h,l,brick);
        double front = z-l/2;
        prop(x,h-.24,z,w+.32,.25,l+.3,0x928076);
        prop(x,h,z,w-.44,.25,l-.44,0x465262);
        prop(x+w*.28,h+.25,z+1,1.6,.78,2.5,0x8393a0);
        for (int i=0; i<3; i++) prop(x+w*.28,h+1.04,z+.25+.7*i,1.2,.06,.28,0x202839);
        for (int side : new int[]{-1,1}) {
            prop(x+side*w*.46,h+.24,z,.13,.28,l-.43,0x95715d);
            for (double p=-l/2+1; p<l/2; p+=1.7)
                prop(x+side*w*.501,h-1.6,z+p,.06,.77,1,rng.nextBoolean()?0xeca25c:0x202937);
        }
        prop(x,0,front,2.76,3.1,.12,0x222b34);
        for (int i=0; i<9; i++) prop(x,.16+i*.32,front-.09,2.6,.24,.06,0x536070);
        prop(x,3.28,front-.06,2.2,.16,.2,0xffc481);
        for (int i : new int[]{-1,1}) prop(x+i*1.46,0,front-.12,.21,3.1,.16,0xffa451);
    }

    private void tree(double x, double z, int color) {
        block(x,0,z,.55,4,.55,0x745041);
        block(x,2.7,z,3.1,1.84,3,color);
        block(x+.25,4.2,z-.15,2.33,1.73,2.17,shade(color,.9));
        prop(x-.74,3.26,z-.72,2,1.21,2.6,shade(color,.81));
    }

    Street() {
        block(0,-1,-3,130,1,130,0x4d5861);
        for (int i=-8; i<26; i++) {
            double z = i*1.75;
            for (int k=-9; k<=9; k++) {
                double x = k*2.2;
                int shade = rng.nextInt(9);
                prop(x,0,z,2.18,.009,1.73,0x4a515c + shade*0x010101);
            }
            for (int side : new int[]{-1,1}) {
                prop(side*5.24,0,z,.13,.023,1.76,0xc5a264);
                prop(side*5.56,0,z,.36,.12,1.7,0x8c8980);
            }
            if (i%2 == 0) prop(.42,.01,z,.19,.01,1.67,0xdad2ae);
        }
        for (int i=0; i<6; i++) block(0,-.04,31+2*i,52,1.04+i,26-4*i,0x576559+i*0x020303);
        warehouse(-8.5, 8, 5, 5.3, 7, 0x934634);
        warehouse(9, 8, 6, 6, 11, 0x625768);
        warehouse(-17, 11, 4, 4, 10, 0x5a8086);
        warehouse(14, -4, 7, 4, 9, 0xaa6846);
        warehouse(-11, -6, 8, 5, 8, 0x8f7255);
        tree(-5.2,2.4,0x988343);
        tree(5.3, 4.5, 0x62864d);
        tree(-8.7,15.7,0x788352);
        tree(6.8,16,0xb46e35);
        for (int x=-24; x<=24; x+=5) {
            double h = rng.nextDouble(4,16);
            prop(x,5,40+rng.nextDouble(4),4,h,5,0x324455);
        }
        for (int side : new int[]{-1,1}) {
            for (int z=-18; z<=28; z+=6) {
                double h = rng.nextInt(4,10);
                double x = side*rng.nextInt(23,32);
                prop(x,0,z,8,h,5.8,0x435365);
                prop(x,h,z,8.1,.22,5.92,0x8c8170);
                for (int k=-2; k<=2; k++) prop(x-4.03*side,h-1.6,z+k,.12,.65,.55,
                        rng.nextBoolean()?0xd89650:0x252a33);
            }
            for (int i=0; i<6; i++) {
                double x = side*(2+3*i);
                prop(x,0,-14,2.98,2.2,6,i%2==0?0x72504a:0x485a68);
                for (int j=-3; j<=3; j++) prop(x+j*.38,0,-11,.05,2.16,.08,0x998679);
            }
        }
        for (int x=-50; x<=40; x+=8) {
            for (int z=-50; z<=20; z+=9) {
                if (x>=-30 && z>=-18) continue;
                double h = rng.nextDouble(5,21);
                prop(x,0,z,7,h,8,0x3a5366);
                prop(x+.8,h,z,3,.7,3,0x627480);
                for (int floor=2; floor<h; floor+=3) {
                    int light = rng.nextDouble() > .75 ? 0xb78756 : 0x253248;
                    prop(x,floor,z+4,6,.65,.02,light);
                    prop(x+3.5,floor,z,.02,.65,6,light);
                }
            }
        }
        for (int i=0; i<140; i++) {
            double x = rng.nextDouble(-5,5), z = rng.nextDouble(-7,17);
            prop(x,.012,z,rng.nextDouble(.04,.24),.017,rng.nextDouble(.06,.4),0x393b41);
        }
    }

    void helicopter(P anchor, double t) {
        teammate(anchor.add(new P(2,0,-3.6)),0x38c1d6,0,false);
        teammate(anchor.add(new P(0,0,-1.6)),0xd29d43,0,false);
        teammate(anchor.add(new P(0,0,-3.6)),0x65888a,0,false);
        teammate(anchor.add(new P(-2,0,-2.6)),0x718598,0,false);
        for (var block : Airframe.parts()) {
            double angle = block.y() == 4 ? t*Math.PI*2 : 0;
            double c = Math.cos(angle), s = Math.sin(angle);
            P u = new P(c,0,s), v = new P(-s,0,c);
            P center = anchor.add(new P(0,block.y(),-2.6))
                    .add(u.times(block.z())).sub(v.times(block.x()));
            int rgb = switch (block.block()) {
                case "red_concrete" -> 0xdf382f;
                case "white_concrete" -> 0xe7eddf;
                case "yellow_concrete" -> 0xffc330;
                case "black_concrete" -> 0x242835;
                case "barrel" -> 0x916135;
                case "crafting_table" -> 0xd58b48;
                case "sea_lantern" -> 0xb5f9fc;
                case "redstone_lamp" -> 0x955834;
                case "iron_block" -> 0x9caabc;
                default -> 0x485264;
            };
            solid(actors,center,u.times(.499),v.times(.499),UP.times(.999),rgb);
        }
    }

    void rod(P a, P b, double width, int color) {
        P axis = b.sub(a);
        P helper = Math.abs(axis.unit().y()) > .87 ? new P(0,0,1) : UP;
        P u = axis.unit().cross(helper).times(.5*width);
        solid(actors,a,u,axis.unit().cross(u),axis,color);
    }

    private void moving(P p, double w, double h, double l, int color) {
        box(actors,p.x(),p.y(),p.z(),w,h,l,color);
    }

    void teammate(P p, int jacket, double t, boolean climbing) {
        moving(p.add(UP.times(.66)), .57,.74,.38,jacket);
        moving(p.add(UP.times(.87)), .584,.115,.41,0xffefc2);
        moving(p.add(UP.times(1.4)), .45,.4,.45,0x352e35);
        moving(p.add(UP.times(1.72)), .56,.2,.56,0xfbf1d0);
        moving(p.add(UP.times(1.59)), .51,.09,.5,0xff9e3b);
        moving(p.add(new P(0,.82,.21)),.42,.47,.2,0x27343d);
        moving(p.add(new P(0,1.06,.32)),.37,.08,.04,0xffca60);
        for (int sign : new int[]{-1,1}) {
            double swing = sign * Math.sin(7*t);
            P a = p.add(new P(.16*sign,.75,0));
            P b = p.add(new P(.16*sign,climbing?.24+.2*swing:.04,.18*swing));
            rod(a,b,.23,0x273349);
            P shoulder = p.add(new P(sign*.34,1.34,0));
            P hand = p.add(new P(sign*.39,climbing?1.66-.2*swing:.83,climbing?-.4:-.23*swing));
            rod(shoulder,hand,.19,jacket);
            moving(hand,.19,.16,.2,0xffcd89);
        }
    }

    void crowd(FogField field, double t) {
        actors.clear();
        wakes.clear();
        for (int street=0; street<3; street++) {
            int lanes = street == 1 ? 6 : 4;
            for (int row=0;row<20;row++) for (int lane=0;lane<lanes;lane++) {
                int id = street*400 + row*7 + lane;
                double walk = 5.2*t + id*4.7;
                double advance = t * (.72 + .12*Math.sin(id));
                double z = 7 + 1.65*row + .63*Math.sin(3.13*id) - advance;
                double x;
                if (street==0) {
                    x = -4.55 + lane*.96;
                    x += 1.5 * Math.clamp((6-z)/3,0,1);
                    z = Math.max(1.3+.38*lane + .14*Math.sin(walk),z);
                } else if (street==1) {
                    x = -.15 + lane*.96;
                    z = Math.max(1+.6*lane, z + 6);
                } else {
                    x = -14.34 + lane*.92;
                    if (z<3) {
                        x += 3-z;
                        z = 2 + lane*.55;
                    }
                }
                x += .14*Math.cos(walk*.5);
                double y = z>=18 ? 1 + Math.floor((z-18)/4) : 0;
                P base = new P(x,y+.04+.045*Math.abs(Math.cos(walk)),z);
                int coat = switch (id%5) {
                    case 0 -> 0x43545a; case 1 -> 0x4e594d; case 2 -> 0x594245;
                    case 3 -> 0x545565; default -> 0x363442;
                };
                int skin = switch (id%3) {
                    case 0 -> 0x99a588; case 1 -> 0x788b79; default -> 0xb0a28b;
                };
                double lunge = z<3 ? .55*Math.pow(.5+.5*Math.sin(3.4*t+id),4) : 0;
                base = base.add(new P(0,0,-lunge));
                moving(new P(x,y+.037,base.z()),.66,.001,.55,0x343742);
                moving(base.add(UP.times(.68)), .56,.73,.33,coat);
                P head = base.add(new P(.035*Math.sin(walk),1.38,-.11-lunge*.35));
                moving(head,.49,.45,.49,skin);
                moving(head.add(UP.times(.38)),.51,.11,.49,0x312f36);
                for (int s : new int[]{-1,1}) {
                    double swing = Math.sin(walk)*s;
                    moving(head.add(new P(s*.124,.24,-.248)),.085,.059,.034,0xff9c47);
                    P joint = base.add(new P(s*.153,.71,0));
                    rod(joint,base.add(new P(.153*s,0,.23*swing)),.21,0x202431);
                    joint = base.add(new P(s*.32,1.31,0));
                    P fist = joint.add(new P(.08*s,.24*swing-.1+lunge*.56,-.62-.45*lunge));
                    rod(joint,fist,.18,skin);
                }
                wakes.addAll(FogMesh.wake(field,base.x(),base.y(),base.z(),walk));
            }
        }
    }
}
