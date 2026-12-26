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
                show.tick(elapsed < 80 ? 84 : !ring || elapsed < 118 ? 46 : 128, Math.min(3, elapsed / 40));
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
        int x = nether ? 0 : 100;
        player.teleportTo(level, x + .5, nether ? 181 : 177, nether ? -48 : -46,
                Set.of(), 0, nether ? 7 : 3, false);
        ring = !nether;
        var origin = new BlockPos(x, 176, 0);
        if (!nether) lavaBasin(level, origin);
        show = nether ? GateShow.nether(level, origin) : GateShow.end(level, origin, 0);
        elapsed = 0;
        return 1;
    }

    // Only the flat-world fixture needs a stand-in for the Nether's sea.
    private void lavaBasin(ServerLevel level, BlockPos origin) {
        for (int y = -27; y <= -26; y++) {
            for (int x = -35; x <= 35; x++) {
                for (int z = -18; z <= 35; z++) {
                    boolean wall = y == -27 || Math.abs(x) == 35 || z == -18 || z == 35;
                    var block = wall ? Blocks.BLACKSTONE : Blocks.LAVA;
                    level.setBlock(origin.offset(x, y, z), block.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    private void stop() {
        if (show != null) show.close();
        show = null;
    }
}
