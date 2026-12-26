package dev.beijong.mcblack;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** One-way route in the reserved area of a fresh game world. */
final class GatePassage {
    private GateShow show;
    private int clearedThrough = -19;
    private int nextApproach = -64;

    void tick(Sortie sortie, Flight.Point previous, boolean advancing) {
        var level = sortie.level;
        var flight = sortie.flight;
        if (level.dimension() == Level.NETHER) {
            netherThrough(level, (int) flight.position().z() + 96);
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

    private static void ticket(ServerLevel level, Flight.Point exit) {
        var block = BlockPos.containing(exit.x(), exit.y(), exit.z());
        level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, ChunkPos.containing(block), 3);
    }

    /** Clear each slice once, before the supply sites or the End gate are built. */
    void netherThrough(ServerLevel level, int z) {
        int end = Math.min(570, z);
        if (end <= clearedThrough) return;
        clear(level, new BlockPos(-18, 54, clearedThrough + 1), new BlockPos(18, 96, end));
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
