package dev.beijong.mcblack;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;

import static dev.beijong.mcblack.FogMesh.*;

/** Distant silhouettes in the swept mist. No entities or contacts in the playable foreground. */
final class FogRanks {
    static int draw(FogField field, BlackTide.Scene scene, BlockPos yard, Predicate<BlockPos> clear, List<Quad> out) {
        var tide = field.tide();
        if (tide.frontZ() < yard.getZ()-34 || tide.crestY() < yard.getY()-1) return 0;
        int count = 0;
        for (int side = 0; side < 2; side++) {
            boolean ridge = side == 0;
            int rows = ridge ? 12 : 9;
            double spacing = ridge ? 1.32 : 1.38;
            for (int lane=0; lane<11; lane++) for (int row=0; row<rows; row++) {
                double seed = 1.74 * lane + 6.53 * row * (lane + 1);
                double flow = row + .39*Math.sin(seed) + tide.tick()*(.060+.006*Math.cos(lane*3.1));
                double along = (flow % rows) * spacing;
                double across = lane*1.13 + .19*Math.sin(seed*5 + tide.tick()*.035);
                double x = yard.getX() + (ridge ? -5.35+across : -34+along);
                double z = yard.getZ() + (ridge ? -30+along : 2.5+across);
                int step = ridge ? Math.max(0, 4-Math.abs((int)Math.floor(z)-yard.getZ()+21)/2) : 0;
                int y = yard.getY()+1+step;
                if (tide.height(x,z) < y+.9) continue;
                double visible = field.opening(scene,x,y+1,z);
                if (visible < .12 || !clear.test(new BlockPos((int)Math.floor(x),y,(int)Math.floor(z)))) continue;
                double fade = Math.clamp(Math.min(along,rows*spacing-along)/1.4,0,1);
                if (fade < .05) continue;
                var walker = new Walker(out,x,y,z,ridge,visible*fade*.94);
                walker.stride(Math.sin(seed+tide.tick()*.31), Math.sin(seed*2.7) > .35);
                count++;
            }
        }
        return count;
    }

    // Two running columns face inward along the world X and Z axes respectively.
    private record Walker(List<Quad> out, double x, int y, double z, boolean ridge, double opacity) {
        Vertex point(double across, double up, double ahead, int rgb) {
            return new Vertex(x + (ridge ? across : ahead), y+up, z + (ridge ? ahead : across), tint(rgb,opacity));
        }

        void stride(double swing, boolean pale) {
            double bob = .08*Math.abs(swing);
            for (int side : new int[]{-1,1}) {
                double leg = side*swing*.19;
                block(side*.14, 0, leg, .12,.76+bob,.13,0x1f223e,0x303453);
                block(side*.36, 1.13+bob+.09*side*swing, .29, .1,.2,.36,0x354638,0x64815d);
            }
            block(0,.7+bob,0,.26,.73,.16,0x12505a,0x216c75);
            block(0,1.42+bob,.1,.26,.5,.25,0x435644,pale ? 0x9aa3ab : 0x708467);
        }

        // Show the front, outer side and cap at the scale of the distant line.
        void block(double w, double bottom, double d, double r, double height, double depth, int front, int cap) {
            double a=w-r,b=w+r,lo=d-depth,hi=d+depth,top=bottom+height;
            out.add(new Quad(point(a,bottom,hi,front),point(b,bottom,hi,front),
                    point(b,top,hi,front),point(a,top,hi,front)));
            out.add(new Quad(point(a,top,lo,cap),point(a,top,hi,cap),
                    point(b,top,hi,cap),point(b,top,lo,cap)));
            double edge = w<0 ? a : b;
            out.add(new Quad(point(edge,bottom,lo,front),point(edge,top,lo,front),
                    point(edge,top,hi,front),point(edge,bottom,hi,front)));
        }
    }
}
