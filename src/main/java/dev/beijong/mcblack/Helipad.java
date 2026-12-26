package dev.beijong.mcblack;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

final class Helipad {
    static final BlockPos DECK = new BlockPos(0, 160, 0);

    static boolean clear(ServerLevel level) {
        for (var pos : BlockPos.betweenClosed(-12, 158, -12, 12, 165, 12)) {
            if (!level.getBlockState(pos).isAir()) return false;
        }
        return true;
    }

    static void build(ServerLevel level, Set<BlockPos> placed) {
        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                int edge = Math.max(Math.abs(x), Math.abs(z));
                Block block = edge == 12 ? Blocks.CONCRETE.yellow() : edge == 8 ? Blocks.CONCRETE.white()
                        : edge == 11 && (x == 0 || z == 0) ? Blocks.SEA_LANTERN : Blocks.CONCRETE.gray();
                level.setBlock(DECK.offset(x, -2, z), block.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        for (var part : Airframe.parts()) {
            BlockPos pos = DECK.offset(part.x(), part.y(), part.z());
            Block block = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(part.block()));
            var state = block.defaultBlockState();
            if (state.is(Blocks.BARREL)) state = state.setValue(BarrelBlock.FACING, Direction.SOUTH);
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
            placed.add(pos);
        }
        BlockPos stash = DECK.offset(10, -1, 8);
        level.setBlockAndUpdate(stash, Blocks.CHEST.defaultBlockState());
        if (level.getBlockEntity(stash) instanceof ChestBlockEntity chest) {
            chest.setItem(0, new ItemStack(Items.COAL, 12));
            chest.setItem(1, new ItemStack(Items.COOKED_BEEF, 14));
            chest.setItem(2, new ItemStack(Items.OAK_PLANKS, 32));
            chest.setItem(3, new ItemStack(Items.IRON_INGOT, 8));
        }
    }

    static void welcome(ServerLevel level, ServerPlayer player, int place) {
        int side = place % 2 == 0 ? -1 : 1;
        player.teleportTo(level, 0.5 + side * 4, 159, 0.5 + place / 2 - 1.5, Set.of(), side * 90, 0, true);
        player.addItem(new ItemStack(Items.IRON_PICKAXE));
        player.addItem(new ItemStack(Items.STONE_AXE));
        player.addItem(new ItemStack(Items.OAK_PLANKS, 16));
        player.addItem(new ItemStack(Items.BREAD, 5));
        player.sendSystemMessage(Component.literal(
            "可先拆改机体。空手右键甲板磁石或 /black assemble 装配，再用 /black pilot、copilot 或 board 登机。东南角有补给箱。手持燃料用 /black fuel 投入一件。"));
    }
}
