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

    private static final int LOT_MIN_X = -15, LOT_MAX_X = -6, LOT_MIN_Z = 7, LOT_MAX_Z = 15;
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
        return center.offset(chest(kind));
    }

    private static BlockPos chest(Kind kind) {
        return open(kind) ? new BlockPos(-11, 1, 0) : new BlockPos(0, 1, 3);
    }

    private static boolean open(Kind kind) {
        return kind == Kind.YARD || kind == Kind.WIDE;
    }

    public static void build(Terrain t, Kind kind) {
        if (open(kind)) {
            apron(t, kind == Kind.YARD);
            if (kind == Kind.YARD) street(t);
            mast(t, -13, 0);
        } else {
            ledge(t, kind == Kind.ROOF);
            mast(t, 0, 5);
        }
        var chest = chest(kind);
        t.put(chest.getX(), chest.getY(), chest.getZ(), "chest");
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

    private static void street(Terrain t) {
        // Continue past the shop. The western approach and its pursuers have
        // real footing beyond the corner, even when the building is lifted.
        for (int x = -35; x < -16; x++) for (int z = 0; z <= 16; z++) {
            t.column(x,-2,-1,z,"stone");
            t.column(x,1,3,z,"air");
            String road = z < 2 || z > 13 ? "moss_block" : "gray_concrete";
            if (z == 2 || z == 13) road = "polished_andesite";
            if (z == 7 && x % 5 < -1) road = "white_concrete";
            t.put(x,0,z,road);
        }
        // A shallow seam away from the skids, the footpath and both faults.
        for (int x = -13; x <= -10; x++) {
            t.column(x, -1, 0, -4, "coal_ore");
            t.put(x, 0, -5, x % 2 == 0 ? "iron_ore" : "stone");
        }
        // The rear approach climbs a ridge clear of the tail. Zombies must walk over it.
        for (int z = -31; z < -12; z++) for (int x = -6; x <= 6; x++) {
            int height = Math.max(0, 4 - Math.abs(z + 21) / 2);
            t.column(x, -3, height - 1, z, "stone");
            t.put(x, height, z, Math.abs(x) < 4 ? "gravel" : "moss_block");
            t.column(x, height + 1, height + 4, z, "air");
        }

        for (int z = -12; z <= 16; z++) {
            for (int x = 8; x <= 15; x++) {
                t.put(x, -4, z, "granite");
                t.put(x, -9, z, "deepslate");
                String top = x == 8 || x == 15 ? "polished_andesite" :
                        x == 11 && Math.floorMod(z, 5) < 3 ? "white_concrete" : "black_concrete";
                t.put(x, 0, z, top);
            }
            t.put(11 + bend(z), 0, z, "cracked_deepslate_tiles");
            if (z%8 == 0) {
                t.column(15, 1, 4, z, "polished_deepslate");
                t.put(14, 4, z, "sea_lantern");
            }
        }
        for (int x = LOT_MIN_X; x <= LOT_MAX_X; x++) for (int z = LOT_MIN_Z; z <= LOT_MAX_Z; z++)
            t.put(x, 0, z, "moss_block");
        for (int x = -14; x <= -10; x++) for (int z = 12; z <= 14; z++) {
            if (x == -14 || x == -10 || z == 12 || z == 14) {
                t.column(x, 1, 3, z, "bricks");
                if (x == -12) t.column(x, 1, 2, z, "air");
                if (x == -10 && z == 13) t.put(x, 2, z, "sea_lantern");
            }
        }
        for (int x = -15; x <= -9; x++) for (int z = 11; z <= 15; z++)
            t.put(x, 6 - Math.abs(13-z), z, "warped_planks");
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            int distance = Math.abs(dx) + Math.abs(dz);
            if (distance <= 3) t.column(-8+dx, 4, 7-distance, 9+dz, "oak_leaves");
        }
        t.column(-8, 1, 5, 9, "oak_log");
    }

    private static int bend(int z) {
        return (int) Math.round(Math.sin(z * .68));
    }

    @FunctionalInterface
    public interface Lift {
        void copyOneHigher(int x, int y, int z);
    }

    /** Call steps 1..8 in order after the warning. Read the live site so mining stays permanent. */
    public static void quake(ServerLevel level, BlockPos center, boolean rising, int step) {
        quake(terrain(level, center), (x, y, z) -> {
            BlockPos from = center.offset(x,y,z);
            var state = level.getBlockState(from);
            var above = level.getBlockState(from.above());
            if (above != state && !state.hasBlockEntity() && !above.hasBlockEntity())
                level.setBlock(from.above(), state, FLAGS);
        }, rising, step);
    }

    public static void quake(Terrain t, Lift lift, boolean rising, int step) {
        if (step < 1 || step > 8) throw new IllegalArgumentException("quake step must be 1..8");
        if (rising) {
            for (int x = LOT_MIN_X; x <= LOT_MAX_X; x++) for (int z = LOT_MIN_Z; z <= LOT_MAX_Z; z++) {
                for (int y = step + 6; y >= step - 2; y--) lift.copyOneHigher(x, y, z);
                t.put(x, step - 2, z, step%3 == 0 ? "granite" : "stone");
            }
        } else {
            int start = -12 + (step - 1) * 4;
            for (int z = start; z <= Math.min(16, start + 3); z++) {
                int width = z%3 == 0 ? 3 : 2;
                for (int dx = -width; dx <= width; dx++) {
                    int x = 11 + bend(z) + dx;
                    int floor = -13 + Math.abs(dx);
                    t.column(x, floor + 1, 0, z, "air");
                    t.put(x, floor, z, dx == 0 ? "magma_block" : "deepslate");
                }
            }
        }
    }
}
