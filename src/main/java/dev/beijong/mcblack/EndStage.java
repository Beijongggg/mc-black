package dev.beijong.mcblack;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class EndStage {
    static final BlockPos PAD = new BlockPos(0, 78, -90);

    static void build(ServerLevel end) {
        var pos = SupplySite.build(end, SupplySite.Kind.WIDE, PAD);
        var chest = (Container) end.getBlockEntity(pos);
        for (int i = 0; i < 7; i++) {
            chest.setItem(i, new ItemStack(Items.BOW));
            chest.setItem(7 + i, new ItemStack(Items.IRON_PICKAXE));
            chest.setItem(14 + i, new ItemStack(Items.IRON_SWORD));
        }
        for (int i = 21; i < 25; i++) chest.setItem(i, new ItemStack(Items.ARROW, 64));
        chest.setItem(25, new ItemStack(Items.COOKED_BEEF, 32));
        chest.setItem(26, new ItemStack(Items.COAL, 16));
    }

    static String hud(Flight flight, String phase, boolean defeated) {
        var p = flight.position();
        boolean preparing = !defeated && p.z() < PAD.getZ() + 20;
        double z = preparing ? PAD.getZ() + .5 : .5;
        long distance = Math.round(Math.hypot(p.x() - .5, p.z() - z));
        String goal = defeated ? "中央返回门" : preparing ? "整备台" : "末影龙 · 主岛";
        return Instruments.hud(flight.fuelPercent(), flight.aboard(), flight.bearing(.5, z),
                goal + " " + distance + "m " + phase);
    }
}
