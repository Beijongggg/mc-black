package dev.beijong.mcblack;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/** The world owns loose parts, the aircraft owns assembled ones. Never infer ownership from contact. */
final class Assembly {
    static final BlockPos CONTROL = new BlockPos(0, -1, 0);
    static final BlockPos HUB = new BlockPos(0, 4, 0);
    private static final int MOVE = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    final Map<BlockPos, SimpleContainer> cargo = new LinkedHashMap<>();
    final Set<BlockPos> placed = new LinkedHashSet<>();
    private BlockPos origin = Helipad.DECK;
    private int turns;

    BlockPos controller() { return origin.offset(CONTROL); }

    void placed(BlockPos pos) {
        var offset = local(pos);
        if (Math.abs(offset.getX()) <= 10 && Math.abs(offset.getZ()) <= 12
                && offset.getY() >= -1 && offset.getY() <= 4) placed.add(pos.immutable());
    }

    private BlockPos local(BlockPos pos) {
        return pos.subtract(origin).rotate(Rotation.values()[Math.floorMod(-turns, 4)]);
    }

    static Set<BlockPos> connected(Set<BlockPos> built) {
        var joined = new LinkedHashSet<BlockPos>();
        var queue = new ArrayDeque<BlockPos>();
        queue.add(CONTROL);
        while (!queue.isEmpty()) {
            BlockPos next = queue.remove();
            if (next.getY() < -1 || !built.contains(next) || !joined.add(next)) continue;
            for (Direction direction : Direction.values()) queue.add(next.relative(direction));
        }
        return joined;
    }

    String assemble(ServerLevel level, Map<BlockPos, BlockState> blocks) {
        var actual = new LinkedHashMap<BlockPos, BlockState>();
        for (BlockPos pos : placed) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir()) actual.put(local(pos), state);
        }
        var parts = connected(actual.keySet());
        if (!parts.contains(CONTROL) || actual.get(CONTROL).getBlock() != Blocks.LODESTONE)
            return "甲板中央缺少磁石控制器。";
        if (parts.size() > 240) return "机体超过 240 格，请先减重。";
        if (!parts.contains(HUB) || actual.get(HUB).getBlock() != Blocks.IRON_BLOCK
                || !parts.contains(HUB.below()) || actual.get(HUB.below()).getBlock() != Blocks.IRON_BLOCK)
            return "请用上下两枚铁块连接机顶与旋翼。";
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (!parts.contains(HUB.relative(dir))) return "铁块桨毂的四个方向都需要桨叶。";
        }
        for (var seat : Flight.seats()) {
            BlockPos feet = BlockPos.containing(seat.x(), 0, seat.z());
            if (!parts.contains(feet.below()) || actual.containsKey(feet) || actual.containsKey(feet.above()))
                return "座位下需要地板，身体和头顶请留空。检查局部格 " + feet.toShortString();
        }
        Rotation undo = Rotation.values()[Math.floorMod(-turns, 4)];
        Rotation facing = Rotation.values()[turns];
        var barrels = new LinkedHashMap<BlockPos, BarrelBlockEntity>();
        for (BlockPos offset : parts) {
            var state = actual.get(offset);
            if (state.is(Blocks.BARREL) && level.getBlockEntity(origin.offset(offset.rotate(facing)))
                    instanceof BarrelBlockEntity barrel) {
                barrels.put(offset, barrel);
                continue;
            }
            if (state.hasBlockEntity() || !state.getFluidState().isEmpty())
                return "储物请用木桶，先取下其他方块实体及含水部件。";
        }
        // Only move stacks after every assembly check. Empty the source before removing the block.
        for (var offset : parts) {
            var state = actual.get(offset).rotate(undo);
            var barrel = barrels.get(offset);
            if (barrel != null) {
                var hold = new SimpleContainer(barrel.getContainerSize());
                moveStacks(barrel, hold);
                cargo.put(offset, hold);
                state = state.setValue(BarrelBlock.OPEN, false);
            }
            blocks.put(offset, state);
            level.setBlock(origin.offset(offset.rotate(facing)), Blocks.AIR.defaultBlockState(), MOVE);
        }
        placed.clear();
        return "装配完成，共 " + blocks.size() + " 格。/black pilot 进入驾驶席，copilot 进入副驾，board 登机。";
    }

    private static void moveStacks(Container source, Container target) {
        for (int slot = 0; slot < source.getContainerSize(); slot++) {
            target.setItem(slot, source.removeItemNoUpdate(slot));
        }
        target.setChanged();
    }

    /** Snap to the closest cardinal heading. Check every destination before changing the first one. */
    boolean restore(ServerLevel level, Flight flight, Map<BlockPos, BlockState> blocks) {
        var p = flight.position();
        var target = BlockPos.containing(p.x(), p.y(), p.z());
        int quarter = Math.floorMod(Math.round(flight.yaw() / 90), 4);
        Rotation facing = Rotation.values()[quarter];
        var destination = new LinkedHashMap<BlockPos, BlockState>();
        for (var part : blocks.entrySet()) {
            BlockPos pos = target.offset(part.getKey().rotate(facing));
            if (!level.getBlockState(pos).isAir() || !level.getWorldBorder().isWithinBounds(pos)) return false;
            destination.put(pos, part.getValue().rotate(facing));
        }
        origin = target;
        turns = quarter;
        for (var part : destination.entrySet()) {
            level.setBlock(part.getKey(), part.getValue(), MOVE);
            placed.add(part.getKey());
        }
        for (var stored : cargo.entrySet()) {
            var pos = target.offset(stored.getKey().rotate(facing));
            moveStacks(stored.getValue(), (BarrelBlockEntity) level.getBlockEntity(pos));
        }
        cargo.clear();
        flight.align(target.getX() + 0.5, target.getZ() + 0.5, 90 * turns);
        blocks.clear();
        return true;
    }
}
