package dev.beijong.mcblack;

import java.util.HashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Local origin is the solid surface block beneath the belly or rope. Approach along +Z. */
public final class SupplySite {
    public enum Kind { YARD, ROOF, WIDE, NARROW }

    @FunctionalInterface
    public interface Terrain {
        void put(int x, int y, int z, String material);

        default void column(int x, int from, int to, int z, String material) {
            for (int y = from; y <= to; y++) put(x, y, z, material);
        }
    }

    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static Terrain terrain(ServerLevel level, BlockPos center) {
        var states = new HashMap<String, BlockState>();
        return (x, y, z, material) -> {
            BlockPos pos = center.offset(x, y, z);
            if (material.equals("air") && level.getBlockState(pos).isAir()) return;
            BlockState state = states.computeIfAbsent(material, name -> {
                var block = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(name));
                var base = block.defaultBlockState();
                return name.endsWith("_leaves") ? base.setValue(BlockStateProperties.PERSISTENT, true) : base;
            });
            level.setBlock(pos, state, FLAGS);
        };
    }

    /** Generate once in a dedicated arena, before stocking the returned chest. */
    public static BlockPos build(ServerLevel level, Kind kind, BlockPos center) {
        build(terrain(level, center), kind);
        return open(kind) ? center.offset(-11, 1, 0) : center.offset(0, 1, 3);
    }

    private static boolean open(Kind kind) {
        return kind == Kind.YARD || kind == Kind.WIDE;
    }

    public static void build(Terrain t, Kind kind) {
        if (open(kind)) {
            apron(t, kind == Kind.YARD);
            mast(t, -13, 0);
            t.put(-11, 1, 0, "chest");
        } else {
            ledge(t, kind == Kind.ROOF);
            mast(t, 0, 5);
            t.put(0, 1, 3, "chest");
        }
    }

    private static void ledge(Terrain t, boolean roof) {
        for (int x = -10; x <= 11; x++) for (int z = -10; z <= 10; z++) {
            // Clear surrounding terrain too, so there is no second skid-width landing zone.
            t.column(x, -2, 18, z, "air");
            if (Math.abs(x) > 1 || z < -4 || z > 5) continue;
            int depth = 10 + Math.floorMod(x * 5 + z * 3, 5);
            for (int y = -depth; y < 0; y++) {
                if (roof && y < -1 && x != 0 && y%4 != 0 && z%3 != 0) continue;
                t.put(x, y, z, roof ? (y%4 == 0 ? "tuff_bricks" : "bricks")
                        : ((z+x)%3 == 0 ? "polished_basalt" : "blackstone"));
            }
            String face = roof ? "polished_andesite" : "polished_blackstone_bricks";
            if (x != 0) face = z%3 == 0 ? "sea_lantern" : "yellow_concrete";
            t.put(x, 0, z, face);
        }
        if (roof) {
            for (int z = -4; z <= 4; z++) {
                t.column(3, -12, -5 + Math.floorMod(z, 3), z, "bricks");
                if (z%4 == 0) t.column(3, -4, -1, z, "tuff_bricks");
            }
            t.column(1, 1, 3, 4, "bricks");
            t.column(-1, 1, 2, -4, "tuff_bricks");
        }
    }

    private static void mast(Terrain t, int x, int z) {
        t.column(x, 1, 4, z, "polished_deepslate");
        for (int dx = -1; dx <= 1; dx++) {
            t.column(x + dx, 5, 7, z, "orange_concrete");
            if (dx == 0) t.put(x, 6, z, "shroomlight");
        }
        t.put(x, 4, z, "sea_lantern");
    }

    private static void apron(Terrain t, boolean yard) {
        int width = yard ? 16 : 14;
        for (int x = -width; x <= width; x++) for (int z = -12; z <= (yard ? 16 : 12); z++) {
            int a = Math.abs(x), b = Math.abs(z);
            if (!yard && a + b > 22) continue;
            t.column(x, 1, 18, z, "air");
            int depth = yard ? (x >= 7 ? 14 : 3) : 3 + (width - Math.max(a,b))/2;
            t.column(x, -depth, -1, z, yard ? "stone" : ((x+z)%4 == 0 ? "basalt" : "blackstone"));
            String face = yard ? "gray_concrete" : "polished_blackstone_bricks";
            if ((a == 7 && b >= 4 && b <= 7) || (b == 7 && a >= 4 && a <= 7)
                    || (a == 2 && b <= 3) || (a < 2 && z == 0)) face = "white_concrete";
            if (a == 7 && b == 7) face = "sea_lantern";
            if (x <= -3 && x >= -11 && b == 1) face = x%4 == 0 ? "sea_lantern" : "orange_concrete";
            if (!yard && (a+b == 22 || a == width || b == 12)) face = "gilded_blackstone";
            t.put(x, 0, z, face);
        }
    }
}
