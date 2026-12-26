package dev.beijong.mcblack;

import java.util.List;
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
    enum Start {
        STANDARD, EMPTY;

        List<Airframe.Part> parts() { return this == EMPTY ? List.of() : Airframe.parts(); }
    }

    static final BlockPos DECK = new BlockPos(0, 160, 0);

    static boolean clear(ServerLevel level) {
        for (var pos : BlockPos.betweenClosed(-12, 158, -12, 12, 165, 12)) {
            if (!level.getBlockState(pos).isAir()) return false;
        }
        return true;
    }

    static void build(ServerLevel level, Set<BlockPos> placed, Start start) {
        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                int edge = Math.max(Math.abs(x), Math.abs(z));
                Block block = edge == 12 ? Blocks.CONCRETE.yellow() : edge == 8 ? Blocks.CONCRETE.white()
                        : edge == 11 && (x == 0 || z == 0) ? Blocks.SEA_LANTERN : Blocks.CONCRETE.gray();
                level.setBlock(DECK.offset(x, -2, z), block.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        if (start == Start.EMPTY) supplyBuilders(level);
        for (var part : start.parts()) {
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

    private static void supplyBuilders(ServerLevel level) {
        level.setBlock(DECK.below(2), Blocks.CONCRETE.orange().defaultBlockState(), Block.UPDATE_CLIENTS);
        BlockPos pos = DECK.offset(-10, -1, 8);
        level.setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest))
            throw new IllegalStateException("Building chest missing at " + pos);
        chest.setItem(0, new ItemStack(Items.LODESTONE));
        chest.setItem(1, new ItemStack(Items.IRON_BLOCK, 2));
        chest.setItem(2, new ItemStack(Items.REDSTONE_LAMP));
        chest.setItem(3, new ItemStack(Items.BARREL, 2));
        chest.setItem(4, new ItemStack(Items.SCAFFOLDING, 32));
        chest.setItem(9, new ItemStack(Items.CONCRETE.yellow(), 64));
        chest.setItem(10, new ItemStack(Items.CONCRETE.cyan(), 64));
        chest.setItem(11, new ItemStack(Items.CONCRETE.white(), 64));
        chest.setItem(12, new ItemStack(Items.CONCRETE.black(), 64));
        chest.setItem(13, new ItemStack(Items.STAINED_GLASS.lightBlue(), 64));
        chest.setItem(14, new ItemStack(Items.SEA_LANTERN, 64));
        chest.setItem(15, new ItemStack(Items.CONCRETE.orange(), 64));
    }

    static void welcome(ServerLevel level, ServerPlayer player, int place, Start start) {
        int side = place % 2 == 0 ? -1 : 1;
        player.teleportTo(level, 0.5 + side * 4, 159, 0.5 + place / 2 - 1.5, Set.of(), side * 90, 0, true);
        player.addItem(new ItemStack(Items.IRON_PICKAXE));
        player.addItem(new ItemStack(Items.STONE_AXE));
        player.addItem(new ItemStack(Items.OAK_PLANKS, 16));
        player.addItem(new ItemStack(Items.BREAD, 5));
        String setup = start == Start.EMPTY
            ? "从西南角建材箱取材料。在橙色标记上放磁石，向南造机头。机顶用两格铁块接四向桨叶。"
            : "可先拆改机体。";
        player.sendSystemMessage(Component.literal(setup
            + "空手右键甲板磁石或 /black assemble 装配，再用 /black pilot、copilot 或 board 登机。东南角有补给箱。手持燃料用 /black fuel 投入一件。"));
    }
}
