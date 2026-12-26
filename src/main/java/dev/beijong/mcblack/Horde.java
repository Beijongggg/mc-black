package dev.beijong.mcblack;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Items;

final class Horde {
    private static final int LIMIT = 32;

    /** Two long approaches feed the ridge and the back of the shop. The other half
     * converge on the apron along the painted access lane and the corner by the mast.
     * The usual six-block standoff and live obstruction checks still apply. */
    static List<BlockPos> arrivals(BlackTide tide, BlockPos yard, int deployed) {
        if (deployed >= LIMIT || tide.tick() % 10 != 0) return List.of();
        int lane = (int) (tide.tick() / 10 % 5);
        BlockPos apron = lane % 2 == 0 ? yard.offset(lane + 1, 1, 7) : yard.offset(-6, 1, lane - 1);
        var result = new ArrayList<BlockPos>(4);
        for (var feet : List.of(yard.offset(lane * 2 - 4, 1, -30), yard.offset(-15 + lane, 1, 16),
                apron, yard.offset(-16 + lane, 1, 1))) {
            if (tide.height(feet.getX() + .5, feet.getZ() + .5) > feet.getY() + .5)
                result.add(feet);
            if (deployed + result.size() == LIMIT) break;
        }
        return result;
    }

    private final List<Zombie> pack = new ArrayList<>();

    void clear() {
        pack.forEach(Zombie::discard);
        pack.clear();
    }

    void tick(ServerLevel level, BlackTide tide, List<YardQuake> yards) {
        if (tide.tick() % 10 != 0) return;
        var players = level.players().stream().filter(Pursuit::vulnerable).toList();
        pack.removeIf(mob -> {
            if (!mob.isAlive()) return true;
            var prey = nearest(players, mob.blockPosition());
            if (prey == null) {
                mob.discard();
                return true;
            }
            if (mob.getTarget() != prey) mob.setTarget(prey);
            return false;
        });
        if (players.isEmpty() || pack.size() >= LIMIT) return;
        for (var yard : yards) {
            if (nearest(players, yard.center()) == null) continue;
            for (var feet : arrivals(tide, yard.center(), pack.size())) spawn(level, feet, players);
            return;
        }
        // Elsewhere, probe just one column around a survivor, never force a chunk load.
        long pulse = tide.tick() / 10;
        var player = players.get((int) (pulse % players.size()));
        double angle = pulse * 2.4;
        var column = player.blockPosition().offset((int) (13 * Math.cos(angle)), 2, (int) (13 * Math.sin(angle)));
        if (tide.height(column.getX(), column.getZ()) < column.getY() - 10) return;
        for (int i = 0; i <= 10; i++) {
            var feet = column.below(i);
            if (tide.height(feet.getX(), feet.getZ()) > feet.getY() + .5 && spawn(level, feet, players)) break;
        }
    }

    private boolean spawn(ServerLevel level, BlockPos feet, List<ServerPlayer> players) {
        var prey = nearest(players, feet);
        if (prey == null || prey.distanceToSqr(feet.getX() + .5, feet.getY(), feet.getZ() + .5) < 36
                || !level.isPositionEntityTicking(feet) || !level.isEmptyBlock(feet) || !level.isEmptyBlock(feet.above())
                || !level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)) return false;
        var mob = new Zombie(level);
        mob.snapTo(feet.getX() + .5, feet.getY(), feet.getZ() + .5, 0, 0);
        mob.setItemSlot(EquipmentSlot.HEAD, Items.IRON_HELMET.getDefaultInstance());
        mob.setDropChance(EquipmentSlot.HEAD, 0);
        if (!level.addFreshEntity(mob)) return false;
        mob.setTarget(prey);
        pack.add(mob);
        return true;
    }

    private static ServerPlayer nearest(List<ServerPlayer> players, BlockPos feet) {
        ServerPlayer prey = null;
        double best = 64 * 64;
        for (var player : players) {
            double d = player.distanceToSqr(feet.getX()+.5, feet.getY(), feet.getZ()+.5);
            if (d < best) {
                prey = player;
                best = d;
            }
        }
        return prey;
    }
}
