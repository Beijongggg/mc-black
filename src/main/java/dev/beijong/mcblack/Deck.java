package dev.beijong.mcblack;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.ItemTags;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Flight coordinates use the centre of each floor tile. Minecraft block hits use its corner. */
final class Deck {
    private static final List<AABB> CUBE = List.of(new AABB(0, 0, 0, 1, 1, 1));

    static BlockHitResult aim(Vec3 eye, Vec3 direction, double range, Set<BlockPos> parts) {
        Vec3 start = eye.add(.5, 0, .5);
        Vec3 end = start.add(direction.scale(range));
        BlockHitResult nearest = null;
        for (var pos : parts) {
            if (pos.getY() >= 4) continue;
            var hit = AABB.clip(CUBE, start, end, pos);
            if (hit != null) {
                nearest = hit;
                end = hit.getLocation();
            }
        }
        return nearest;
    }

    // Walk from the cabin to a standing position, then use the very same ray as /black cut or use.
    boolean reachable(BlockPos target) {
        if (target.getY() >= 4) return false;
        var parts = sortie.blocks.keySet();
        var queue = new ArrayDeque<BlockPos>();
        var visited = new HashSet<BlockPos>();
        for (var seat : Flight.seats()) queue.add(BlockPos.containing(seat.x(), 0, seat.z()));
        while (!queue.isEmpty()) {
            var feet = queue.remove();
            if (!visited.add(feet) || !parts.contains(feet.below())
                    || parts.contains(feet) || parts.contains(feet.above())) continue;
            for (var side : Direction.Plane.HORIZONTAL) queue.add(feet.relative(side));
            var eye = new Vec3(feet.getX(), 1.62, feet.getZ());
            for (var face : Direction.values()) {
                if (parts.contains(target.relative(face))) continue;
                var point = new Vec3(target.getX() + .49 * face.getStepX(),
                        target.getY() + .5 + .49 * face.getStepY(), target.getZ() + .49 * face.getStepZ());
                var ray = point.subtract(eye);
                if (ray.length() > 4.5) continue;
                var hit = aim(eye, ray.normalize(), 4.5, parts);
                if (hit != null && hit.getBlockPos().equals(target)) return true;
            }
        }
        return false;
    }

    private final Sortie sortie;

    Deck(Sortie sortie) {
        this.sortie = sortie;
    }

    private Vec3 local(Vec3 pos) {
        var p = sortie.flight.local(pos.x, pos.y, pos.z);
        return new Vec3(p.x(), p.y(), p.z());
    }

    private BlockHitResult target(ServerPlayer player) {
        if (!sortie.flight.walking(player.getUUID()) || !player.isAlive() || player.level() != sortie.level)
            return null;
        Vec3 eye = player.getEyePosition();
        Vec3 start = local(eye);
        return aim(start, local(eye.add(player.getLookAngle())).subtract(start),
                player.blockInteractionRange(), sortie.blocks.keySet());
    }

    byte focus(ServerPlayer player) {
        var hit = target(player);
        if (hit == null) return DeckFocus.NONE;
        var state = sortie.blocks.get(hit.getBlockPos());
        return state.is(Blocks.BARREL) || state.is(Blocks.CRAFTING_TABLE) ? DeckFocus.OPENABLE : DeckFocus.SURFACE;
    }

    private boolean nearby(Player player, BlockPos pos) {
        return player.level() == sortie.level && sortie.flight.walking(player.getUUID())
                && local(player.getEyePosition()).distanceToSqr(pos.getX(), pos.getY() + .5, pos.getZ()) < 36;
    }

    String use(ServerPlayer player) {
        var hit = target(player);
        if (hit == null) return "请在机上瞄准机身方块。";
        var pos = hit.getBlockPos();
        var box = sortie.cargo.get(pos);
        if (box != null) {
            player.openMenu(new SimpleMenuProvider((id, inventory, opener) ->
                    new ChestMenu(MenuType.GENERIC_9x3, id, inventory, box, 3) {
                        @Override public boolean stillValid(Player user) {
                            return nearby(user, pos) && sortie.cargo.get(pos) == box;
                        }
                    }, Component.literal("机上公共箱")));
            return "已打开机上公共箱。";
        }
        if (sortie.blocks.get(pos).is(Blocks.CRAFTING_TABLE)) {
            var access = ContainerLevelAccess.create(sortie.level, player.blockPosition());
            player.openMenu(new SimpleMenuProvider((id, inventory, opener) ->
                    new CraftingMenu(id, inventory, access) {
                        @Override public boolean stillValid(Player user) {
                            var table = sortie.blocks.get(pos);
                            return nearby(user, pos) && table != null && table.is(Blocks.CRAFTING_TABLE);
                        }
                    }, Component.translatable("container.crafting")));
            return "已打开机上工作台。";
        }
        return "请对准木桶或工作台。";
    }

    static boolean canExtend(Set<BlockPos> parts, BlockPos pos) {
        if (Math.abs(pos.getX()) > 10 || Math.abs(pos.getZ()) > 12 || pos.getY() < -1
                || pos.getY() > 3 || parts.contains(pos) || parts.size() >= 240) return false;
        for (var seat : Flight.seats()) {
            if (pos.getX() == seat.x() && pos.getZ() == seat.z() && pos.getY() >= 0 && pos.getY() <= 1)
                return false;
        }
        for (Direction dir : Direction.values()) if (parts.contains(pos.relative(dir))) return true;
        return false;
    }

    static boolean canDetach(Set<BlockPos> parts, BlockPos pos) {
        if (pos.equals(Assembly.CONTROL) || pos.equals(Assembly.HUB.below()) || pos.getY() >= 4) return false;
        for (var seat : Flight.seats()) {
            if (pos.getY() == -1 && pos.getX() == seat.x() && pos.getZ() == seat.z()) return false;
        }
        var remainder = new HashSet<>(parts);
        return remainder.remove(pos) && Assembly.connected(remainder).size() == remainder.size();
    }

    String place(ServerPlayer player) {
        var hit = target(player);
        if (hit == null) return "请对准机载方块的外侧。";
        var stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof BlockItem block)) return "请主手拿一格完整方块。";
        var pos = hit.getBlockPos().relative(hit.getDirection());
        var state = block.getBlock().defaultBlockState();
        if (!canExtend(sortie.blocks.keySet(), pos)) return "请避开座位和旋翼，保持机体在装配范围内。";
        if (state.hasBlockEntity() || !state.getFluidState().isEmpty()
                || !state.isCollisionShapeFullBlock(sortie.level, player.blockPosition()))
            return "空中可加搭木板等完整方块。";
        for (var feet : sortie.flight.crew().values()) {
            if (Math.abs(feet.x() - pos.getX()) < .8 && Math.abs(feet.z() - pos.getZ()) < .8
                    && feet.y() < pos.getY() + 1 && feet.y() + 1.8 > pos.getY()) return "这格有人。";
        }
        sortie.blocks.put(pos, state);
        if (!sortie.clear(sortie.flight.position())) {
            sortie.blocks.remove(pos);
            return "这格碰到了地形。";
        }
        stack.consume(1, player);
        sound(player, state, false);
        return "已搭上 " + state.getBlock().getName().getString() + "。";
    }

    boolean emergencyPlank(BlockPos pos) {
        var state = sortie.blocks.get(pos);
        return pos.getY() == -1 && !state.hasBlockEntity() && state.getBlock().asItem() != Items.AIR
                && Fuel.burnTicks(sortie.level, pos, new ItemStack(state.getBlock())) > 0
                && canDetach(sortie.blocks.keySet(), pos);
    }

    String cut(ServerPlayer player) {
        var hit = target(player);
        if (hit == null) return "请对准要拆的机载方块。";
        var pos = hit.getBlockPos();
        var state = sortie.blocks.get(pos);
        var stack = player.getMainHandItem();
        boolean emergency = stack.isEmpty() && sortie.flight.fuelHeat() == 0 && emergencyPlank(pos);
        if (!emergency && !(stack.is(ItemTags.AXES) || stack.is(ItemTags.PICKAXES))) return "请用斧或镐拆除。";
        if (state.hasBlockEntity() || !canDetach(sortie.blocks.keySet(), pos)) return "请从平台末端拆，保留机舱、座位和木桶。";
        if (state.getDestroySpeed(sortie.level, player.blockPosition()) < 0 || state.getBlock().asItem() == Items.AIR)
            return "无法拆下这格。";
        sortie.detach(pos);
        if (emergency) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(state.getBlock()));
        } else if (!player.isCreative()) {
            stack.hurtAndBreak(1, player, InteractionHand.MAIN_HAND);
            player.getInventory().placeItemBackInInventory(new ItemStack(state.getBlock()), Prediction.SERVER_ONLY);
        }
        sound(player, state, true);
        return "已拆下 " + state.getBlock().getName().getString() + "。";
    }

    private void sound(ServerPlayer player, BlockState state, boolean cut) {
        var sounds = state.getSounds(sortie.level);
        (cut ? sounds.breakSound() : sounds.placeSound()).ifPresent(sound ->
            sortie.level.playSound(null, player.blockPosition(), sound.value(), SoundSource.BLOCKS, .8f, 1f));
        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
    }
}
