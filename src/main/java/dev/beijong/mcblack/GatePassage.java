package dev.beijong.mcblack;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** One-way route in the reserved area of a fresh game world. */
final class GatePassage {
    private GateShow show;
    private final EndGate ring = new EndGate();
    private int coast = 485;
    private static final int END_LAST_ROW = -64;
    private int nextEndRow = -130;
    private int clearedThrough = -19;
    private int nextApproach = -64;

    int pearls() { return ring.pearls(); }

    String offer(Sortie sortie, ServerPlayer player, BlockPos socket, ItemStack hand) {
        var feet = player.blockPosition();
        if (show == null || player.level() != sortie.level || !player.isAlive()
                || sortie.flight.crew().containsKey(player.getUUID()) || sortie.climbing(player.getUUID())
                || !player.onGround() || Math.abs(feet.getX()) > 6 || feet.getY() != 60
                || feet.getZ() < 542 || feet.getZ() >= 550 || !socket.closerToCenterThan(player.position(), 5))
            return "请先沿绳梯登上门框平台。";
        if (!ring.install(socket)) return "这颗珠已经点亮。";
        hand.shrink(1);
        return ring.open() ? "末地门已开启！沿梯回机，等全员登机后再飞入。" : "末影珍珠 " + pearls() + "/3";
    }

    void tick(Sortie sortie, Flight.Point previous, boolean advancing) {
        var level = sortie.level;
        var flight = sortie.flight;
        if (level.dimension() == Level.NETHER) {
            netherThrough(level, (int) flight.position().z() + 96);
            approachRing(level, flight);
            var end = level.getServer().getLevel(Level.END);
            var gate = GateRoute.END;
            if (end != null && gate.distance(flight.position()) <= 120) {
                if (nextEndRow == -130) ticket(end, gate.exit);
                stageEndThrough(end, nextEndRow);
            }
            if (gate.enter(flight, previous, sortie.blocks.keySet(), ring.open() && end != null, advancing)) {
                ticket(end, gate.exit); // may have expired while waiting for the last climber
                stageEndThrough(end, END_LAST_ROW);
                if (sortie.transfer(end, previous)) close();
            }
            return;
        }
        if (level.dimension() != Level.OVERWORLD) return;
        var gate = GateRoute.NETHER;
        double distance = gate.distance(flight.position());
        var nether = level.getServer().getLevel(Level.NETHER);
        if (show == null) {
            if (distance > 216) return;
            // Clear two rows per tick on a normal approach. Finish immediately if the aircraft
            // was placed directly in front of the gate, as in a short rehearsal.
            int through = distance > 168 ? Math.min(18, nextApproach + 1) : 18;
            for (; nextApproach <= through; nextApproach++) {
                boolean atFrame = nextApproach >= -18;
                var c = gate.center.offset(0, 0, nextApproach);
                clear(level, atFrame ? c.offset(-22, -35, 0) : c.offset(-18, -10, 0),
                        atFrame ? c.offset(22, 23, 0) : c.offset(18, 14, 0));
            }
            if (distance > 168) return;
            show = GateShow.nether(level, gate.center);
            if (nether != null) ticket(nether, gate.exit);
        }
        show.tick(distance, 0);
        if (nether == null) {
            gate.enter(flight, previous, sortie.blocks.keySet(), false, advancing);
            return;
        }
        // Start carving while the crew is still on approach. During an ordinary flight
        // a single slice per tick is faster than the aircraft.
        if (distance <= 120 && clearedThrough < 96) netherThrough(nether, clearedThrough + 1);
        if (gate.enter(flight, previous, sortie.blocks.keySet(), true, advancing)) {
            ticket(nether, gate.exit); // the original ticket can expire during a rescue
            netherThrough(nether, 96);
            if (sortie.transfer(nether, previous)) close();
        }
    }

    // One row per tick on approach. A late entrance only pays for the remaining rows.
    // Advancing beyond the last row also prevents restocking after a retreat.
    private void stageEndThrough(ServerLevel end, int row) {
        if (nextEndRow > END_LAST_ROW) return;
        clear(end, new BlockPos(-18, 86, nextEndRow), new BlockPos(18, 116, row));
        nextEndRow = row + 1;
        if (row == END_LAST_ROW) EndStage.build(end);
    }

    private void approachRing(ServerLevel level, Flight flight) {
        var gate = GateRoute.END;
        double distance = gate.distance(flight.position());
        if (show == null) {
            if (distance > 260) return;
            // Reserve the cavern once. Spread it across the last 100 blocks before the vista.
            int through = distance > 168 ? Math.min(590, coast) : 590;
            for (; coast <= through; coast++) {
                clear(level, new BlockPos(-46, 50, coast), new BlockPos(46, 115, coast));
                for (int x = -46; x <= 46; x++) {
                    var surface = new BlockPos(x, 49, coast);
                    int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
                    boolean edge = coast == 485 || coast == 590 || Math.abs(x) == 46;
                    level.setBlock(surface.below(), Blocks.BASALT.defaultBlockState(), flags);
                    level.setBlock(surface, (edge ? Blocks.BLACKSTONE : Blocks.LAVA).defaultBlockState(), flags);
                }
            }
            if (distance > 168) return;
            netherThrough(level, 570);
            show = GateShow.end(level, gate.center, pearls());
        }
        show.tick(distance, pearls(), ring.lit()::get);
    }

    private static void ticket(ServerLevel level, Flight.Point exit) {
        var block = BlockPos.containing(exit.x(), exit.y(), exit.z());
        level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, ChunkPos.containing(block), 3);
    }

    /** Clear each slice once, before the supply sites or the End gate are built. */
    void netherThrough(ServerLevel level, int z) {
        int end = Math.min(570, z);
        if (end <= clearedThrough) return;
        clear(level, new BlockPos(-18, 54, clearedThrough + 1), new BlockPos(18, 96, end));
        Supplies.nether(level, clearedThrough, end);
        clearedThrough = end;
    }

    private static void clear(ServerLevel level, BlockPos from, BlockPos to) {
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
        for (var pos : BlockPos.betweenClosed(from, to)) {
            if (!level.getBlockState(pos).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), flags);
        }
    }

    void close() {
        if (show != null) show.close();
        show = null;
    }
}
