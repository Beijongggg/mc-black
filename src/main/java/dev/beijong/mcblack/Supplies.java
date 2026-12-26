package dev.beijong.mcblack;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

final class Supplies {
    private record Stop(SupplySite.Kind kind, BlockPos ground) {}
    private static final List<Stop> ROUTE = List.of(
            new Stop(SupplySite.Kind.YARD, new YardQuake(false).center()),
            new Stop(SupplySite.Kind.YARD, new YardQuake(true).center()),
            new Stop(SupplySite.Kind.ROOF, new BlockPos(-19, 154, 535)));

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
        var position = flight.position();
        var display = new StringBuilder();
        int count = 0;
        for (var stop : ROUTE) {
            double x = stop.ground.getX() + .5, z = stop.ground.getZ() + .5;
            if (position.z() > z + 25) continue;
            long distance = Math.round(Math.hypot(position.x() - x, position.z() - z));
            double angle = flight.bearing(x, z);
            char arrow = "↑↗→↘↓↙←↖".charAt(Math.floorMod(Math.round(angle / 45), 8));
            display.append(" §6").append(arrow).append(stop.kind == SupplySite.Kind.YARD ? "货场" : "残楼")
                    .append(distance).append('m');
            if (++count == 2) break;
        }
        return display.toString();
    }
}
