package dev.beijong.mcblack;

import java.util.Set;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Standalone capture fixture for a disposable singleplayer world, never bundled with the game. */
public final class GateDemo implements ModInitializer {
    static final int RING_X = 320;
    private GateShow show;
    private int elapsed;
    private boolean ring;

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) ->
            dispatcher.register(Commands.literal("gate20")
                .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                .then(Commands.literal("nether").executes(c -> start(c.getSource().getPlayerOrException(), true)))
                .then(Commands.literal("end").executes(c -> start(c.getSource().getPlayerOrException(), false)))));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (show != null) {
                elapsed++;
                // The pilot may be far away when a player lights the third socket.
                show.tick(elapsed < 80 ? 84 : !ring || elapsed < 118 ? 46 : 180, Math.min(3, elapsed / 40));
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> stop());
    }

    private int start(ServerPlayer player, boolean nether) {
        var level = player.level();
        if (!level.getServer().isSingleplayer() || !player.isSpectator() || !level.isFlat()) {
            player.sendSystemMessage(Component.literal("请在新建的单人超平坦测试世界中使用旁观模式。"));
            return 0;
        }
        stop();
        int x = nether ? 0 : RING_X;
        player.teleportTo(level, x + .5, nether ? 181 : 177, nether ? -48 : -46,
                Set.of(), 0, nether ? 7 : 3, false);
        ring = !nether;
        var origin = new BlockPos(x, 176, 0);
        if (!nether) lavaBasin(level, origin);
        cliffs(level, origin, nether);
        show = nether ? GateShow.nether(level, origin) : GateShow.end(level, origin, 0);
        elapsed = 0;
        return 1;
    }

    // Only the flat-world fixture needs a stand-in for the Nether's sea.
    private void lavaBasin(ServerLevel level, BlockPos origin) {
        for (int y = -27; y <= -26; y++) {
            for (int x = -46; x <= 46; x++) {
                for (int z = -48; z <= 52; z++) {
                    boolean wall = y == -27 || Math.abs(x) == 46 || z == -48 || z == 52;
                    var block = wall ? Blocks.BLACKSTONE : Blocks.LAVA;
                    level.setBlock(origin.offset(x, y, z), block.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    // Build the visible faces only. Overlapping columns hide seams between adjacent spurs.
    private void cliffs(ServerLevel level, BlockPos origin, boolean nether) {
        for (int side : new int[]{-1, 1}) {
            for (int z = nether ? -75 : -53; z <= 49; z++) {
                double wave = Math.sin(z * .16 + side) + .5 * Math.sin(z * .51);
                int rim = 37 + (int) (4 * wave);
                int peak = (int) (13 + 10 * wave + 13 * Math.cos(z * .07 + side));
                for (int y = -40; y <= peak; y++) {
                    int x = rim - Math.max(0, -y) / 4 + Math.max(0, y) / 6;
                    for (int d = 0; d < 2; d++) {
                        rock(level, origin, side * (x + d), y, z, nether);
                    }
                }
                if (nether) {
                    // Continue the broken shelves into the canyon. Leave a deep gap down the centre.
                    int edge = 8 + (int) (3 * Math.sin(z * .25 + side));
                    for (int x = 0; x <= 22; x++) {
                        rock(level, origin, side * x, -40, z, true);
                    }
                    for (int y = -39; y <= -34; y++) rock(level, origin, side * edge, y, z, true);
                    for (int x = edge; x <= rim; x++) {
                        if (x < 21 && z >= -14 && z <= 10) {
                            rock(level, origin, side * x, -35, z, true);
                            continue;
                        }
                        int y = -33 + Math.min(9, (x - edge) / 2) + (int) (2 * wave);
                        rock(level, origin, side * x, y, z, true);
                        rock(level, origin, side * x, y - 1, z, true);
                    }
                }
            }
        }

        // A distant, broken skyline reflected in the lava. The central notch stays below the route.
        for (int x = -48; x <= 48; x++) {
            int z = 41 + (int) (3 * Math.sin(x * .16) + 2 * Math.cos(x * .41));
            int peak = (int) (9 + 17 * Math.sin(x * .14) + 7 * Math.cos(.49 * x));
            if (Math.abs(x) <= 14) peak = Math.min(peak, -13);
            for (int y = -39; y <= peak; y++) {
                for (int d = 0; d < 3; d++) {
                    rock(level, origin, x, y, z + d + (y + 40) / 5, nether);
                }
            }
        }

        if (!nether) return;
        // The low oblique camera sees the beacon through this spur, above the flight corridor's side.
        for (int x = 14; x <= 37; x++) {
            int front = -34 + (int) (2 * Math.sin(x * .52));
            int peak = (int) (3 + 7 * Math.sin(x * .28) + 2 * Math.cos(x * .89));
            for (int z = front - 7; z <= front + 5; z++) {
                int top = peak - Math.abs(z - front) * 3 - Math.max(0, 18 - x) * 4;
                for (int y = -30; y <= top; y++) rock(level, origin, x, y, z, true);
            }
        }
    }

    private void rock(ServerLevel level, BlockPos origin, int x, int y, int z, boolean nether) {
        double seam = Math.sin(.23 * x + .19 * z) + Math.cos(.12 * z - .21 * y);
        Block stone = seam > 1.3 ? Blocks.BLACKSTONE : nether ? Blocks.DEEPSLATE : Blocks.BASALT;
        if (seam < -1.6 && y < -15) stone = Blocks.MAGMA_BLOCK;
        level.setBlock(origin.offset(x, y, z), stone.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private void stop() {
        if (show != null) show.close();
        show = null;
    }
}
