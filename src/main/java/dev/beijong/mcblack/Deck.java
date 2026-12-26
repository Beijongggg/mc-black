package dev.beijong.mcblack;

import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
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
        if (hit == null) return 0;
        var state = sortie.blocks.get(hit.getBlockPos());
        return (byte) (state.is(Blocks.BARREL) || state.is(Blocks.CRAFTING_TABLE) ? 2 : 1);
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
}
