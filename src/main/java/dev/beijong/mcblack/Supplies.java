package dev.beijong.mcblack;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

final class Supplies {
    record Stop(SupplySite.Kind kind, BlockPos ground) {
        BlockPos chest() { return ground.offset(SupplySite.chest(kind)); }
        int farEdge() { return ground.getZ() + 12; }
    }

    static List<Stop> route(boolean nether) { return nether ? NETHER : ROUTE; }

    private static final List<Stop> ROUTE = List.of(
            new Stop(SupplySite.Kind.YARD, new YardQuake(false).center()),
            new Stop(SupplySite.Kind.YARD, new YardQuake(true).center()),
            new Stop(SupplySite.Kind.ROOF, new BlockPos(-19, 154, 535)));

    private static final List<Stop> NETHER = List.of(
            new Stop(SupplySite.Kind.WIDE, new BlockPos(0, 58, 145)),
            new Stop(SupplySite.Kind.NARROW, new BlockPos(-3, 59, 300)),
            new Stop(SupplySite.Kind.WIDE, new BlockPos(0, 58, 465)));

    /** Build exactly when the trailing edge of a site is first clear of rock. */
    static void nether(ServerLevel level, int before, int through) {
        for (var stop : NETHER) {
            int farEdge = stop.farEdge();
            if (farEdge <= before || farEdge > through) continue;
            var pos = SupplySite.build(level, stop.kind, stop.ground);
            stock(level, pos);
            ((ChestBlockEntity) level.getBlockEntity(pos)).setItem(8, new ItemStack(Items.ENDER_PEARL, 2));
        }
    }

    /** Only on the first start, so a revisit cannot restore looted cargo or mined blocks. */
    static void build(ServerLevel level) {
        for (var stop : ROUTE) stock(level, SupplySite.build(level, stop.kind, stop.ground));
    }

    static void stock(ServerLevel level, BlockPos position) {
        if (!(level.getBlockEntity(position) instanceof ChestBlockEntity chest))
            throw new IllegalStateException("Supply chest missing at " + position);
        chest.setItem(0, new ItemStack(Items.COAL, 8));
        chest.setItem(1, new ItemStack(Items.COOKED_BEEF, 16));
        chest.setItem(2, new ItemStack(Items.OAK_PLANKS, 32));
        chest.setItem(3, new ItemStack(Items.IRON_PICKAXE));
        chest.setItem(4, new ItemStack(Items.IRON_SWORD));
        chest.setItem(5, new ItemStack(Items.BOW));
        chest.setItem(6, new ItemStack(Items.ARROW, 48));
        chest.setItem(7, new ItemStack(Items.IRON_CHESTPLATE));
    }

    static String markers(Flight flight) {
        return markers(flight, ROUTE);
    }

    static String netherMarkers(Flight flight) {
        return markers(flight, NETHER);
    }

    private static String markers(Flight flight, List<Stop> stops) {
        var position = flight.position();
        var display = new StringBuilder();
        int count = 0;
        for (var stop : stops) {
            double x = stop.ground.getX() + .5, z = stop.ground.getZ() + .5;
            if (position.z() > z + 25) continue;
            long distance = Math.round(Math.hypot(position.x() - x, position.z() - z));
            double angle = flight.bearing(x, z);
            char arrow = "↑↗→↘↓↙←↖".charAt(Math.floorMod(Math.round(angle / 45), 8));
            display.append(" §6").append(arrow).append(switch (stop.kind) {
                case YARD -> "货场";
                case ROOF -> "残楼";
                case WIDE -> "宽台";
                case NARROW -> "窄台";
            })
                    .append(distance).append('m');
            if (++count == 2) break;
        }
        return display.toString();
    }
}
