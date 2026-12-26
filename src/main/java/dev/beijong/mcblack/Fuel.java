package dev.beijong.mcblack;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;

/** Transient furnace context for vanilla data-driven burn times. Never placed or ticked. */
final class Fuel extends FurnaceBlockEntity {
    private Fuel(BlockPos position) {
        super(position, Blocks.FURNACE.defaultBlockState());
    }

    static int burnTicks(ServerLevel level, BlockPos position, ItemStack stack) {
        if (!stack.has(DataComponents.COOKING_FUEL)) return 0;
        return new Fuel(position).getBurnDuration(level, stack);
    }

    static String feed(Sortie sortie, ServerPlayer player) {
        var flight = sortie.flight;
        if (sortie.blocks.isEmpty()) return "请先装配直升机。";
        if (player.level() != sortie.level || !player.isAlive() || player.isSpectator()
                || !flight.crew().containsKey(player.getUUID()) && !flight.canBoard(
                        new Flight.Point(player.getX(), player.getY(), player.getZ())))
            return "请登机或在落地的直升机旁投料。";
        var stack = player.getMainHandItem();
        int burn = burnTicks(sortie.level, player.blockPosition(), stack);
        if (burn <= 0) return "请主手拿一件熔炉燃料。";
        if (!flight.refuel(burn)) return "油箱已满。";
        if (!player.isCreative()) {
            var remainder = stack.getItem().getCraftingRemainder();
            stack.shrink(1);
            if (remainder != null) {
                if (stack.isEmpty()) player.setItemInHand(InteractionHand.MAIN_HAND, remainder.create());
                else player.getInventory().placeItemBackInInventory(remainder.create(), Prediction.SERVER_ONLY);
            }
        }
        return "投料成功，余油 " + flight.fuelPercent() + "%。";
    }
}
