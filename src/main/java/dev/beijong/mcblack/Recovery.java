package dev.beijong.mcblack;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Only the seven registered crew and the real aircraft can provide emergency fuel. */
final class Recovery {
    private final Sortie sortie;
    private String lastHint;

    Recovery(Sortie sortie) { this.sortie = sortie; }

    void tick(Set<UUID> members) {
        var flight = sortie.flight;
        if (flight.fuelHeat() > 0 || sortie.blocks.isEmpty()) {
            lastHint = null;
            return;
        }
        var players = sortie.level.getServer().getPlayerList();
        var team = members.stream().map(players::getPlayer)
                .filter(p -> p != null && p.isAlive() && !p.isSpectator()).toList();
        if (team.isEmpty()) return;
        String hint = available(team);
        if (!flight.stranded(sortie.pursuit.inFog(flight.position()), hint != null)) {
            if (hint == null) hint = "请尽快带回可燃物。";
            if (!hint.equals(lastHint)) {
                var message = Component.literal("§c断油！" + hint + " 主手拿燃料用 /black fuel。");
                team.forEach(p -> p.sendSystemMessage(message));
                lastHint = hint;
            }
            return;
        }

        for (var player : team) {
            if (player.containerMenu != player.inventoryMenu) player.closeContainer();
            sortie.remove(player.getUUID());
        }
        sortie.ladder.haul();
        sortie.clearProjections();
        sortie.cargo.values().forEach(Container::clearContent);
        sortie.pursuit.reset();
        var dimension = sortie.level.dimension();
        var entry = dimension == Level.END ? GateRoute.END.exit : dimension == Level.NETHER
                ? GateRoute.NETHER.exit : new Flight.Point(.5, Helipad.DECK.getY(), .5);
        var supply = nextSupply();
        flight.recover(entry, supply, sortie);
        for (var player : team) {
            sortie.rejoin(player);
            player.sendSystemMessage(Component.literal("§c全队失守，储备已清空。§r回到入口，补给方向 "
                    + supply.toShortString() + "。/black pilot 接手。"));
        }
        lastHint = null;
    }

    private boolean burns(ItemStack stack) {
        return !stack.isEmpty() && Fuel.burnTicks(sortie.level, BlockPos.ZERO, stack) > 0;
    }

    private boolean fuel(Container box) {
        for (int slot = 0; slot < box.getContainerSize(); slot++)
            if (burns(box.getItem(slot))) return true;
        return false;
    }

    private boolean tools(Container box) {
        for (int slot = 0; slot < box.getContainerSize(); slot++) {
            var item = box.getItem(slot);
            if (item.is(ItemTags.AXES) || item.is(ItemTags.PICKAXES)) return true;
        }
        return false;
    }

    private String available(List<ServerPlayer> team) {
        for (var player : team) {
            if (player.level() == sortie.level && (fuel(player.getInventory()) || burns(player.containerMenu.getCarried())))
                return player.getScoreboardName() + " 携有燃料。";
        }
        if (sortie.cargo.entrySet().stream().anyMatch(e -> fuel(e.getValue()) && sortie.deck.reachable(e.getKey()))) return "请从机上公共箱取燃料。";
        for (var part : sortie.blocks.keySet())
            if (sortie.deck.emergencyPlank(part) && sortie.deck.reachable(part)) return "空手瞄准木平台末端用 /black cut。";
        if (team.stream().anyMatch(p -> p.level() == sortie.level && tools(p.getInventory()))
                || sortie.cargo.entrySet().stream().anyMatch(e -> tools(e.getValue()) && sortie.deck.reachable(e.getKey()))) {
            for (var part : sortie.blocks.entrySet()) {
                var state = part.getValue();
                if (!state.hasBlockEntity() && burns(new ItemStack(state.getBlock()))
                        && Deck.canDetach(sortie.blocks.keySet(), part.getKey()) && sortie.deck.reachable(part.getKey()))
                    return "用斧或镐拆取 " + state.getBlock().getName().getString() + "。";
            }
        }
        return null;
    }

    private BlockPos nextSupply() {
        var level = sortie.level;
        if (level.dimension() == Level.END) return new BlockPos(0, 78, -90);
        boolean nether = level.dimension() == Level.NETHER;
        var stops = nether ? List.of(new BlockPos(0, 58, 145), new BlockPos(-3, 59, 300), new BlockPos(0, 58, 465))
                : List.of(new YardQuake(false).center(), new YardQuake(true).center(), new BlockPos(-19, 154, 535));
        for (var stop : stops) {
            if (nether) sortie.gates.netherThrough(level, stop.getZ() + 12);
            var chest = (nether ? stop.getZ() == 300 : stop.getZ() == 535)
                    ? stop.offset(0, 1, 3) : stop.offset(-11, 1, 0);
            if (level.getBlockEntity(chest) instanceof Container box && fuel(box)) return stop;
        }
        // The yard still has mineable wood and ore even if all chests have been looted.
        return stops.getFirst();
    }
}
