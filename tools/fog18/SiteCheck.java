package dev.beijong.mcblack.checks;

import dev.beijong.mcblack.BlackTide;
import dev.beijong.mcblack.FogSync;
import dev.beijong.mcblack.SupplySite;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import static dev.beijong.mcblack.SupplySite.Kind.*;
import static dev.beijong.mcblack.checks.FogCheck.check;
import static dev.beijong.mcblack.checks.FogCheck.shot;

public final class SiteCheck implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext client) {
        try (var world = client.worldBuilder().adjustSettings(w -> w.setAllowCommands(true)).create()) {
            world.getConnection().waitForChunksDownload();
            var server = world.getServer();
            for (var kind : new SupplySite.Kind[]{YARD, ROOF, WIDE, NARROW}) {
                boolean open = kind == YARD || kind == WIDE;
                boolean nether = kind == WIDE || kind == NARROW;
                var dimension = nether ? Level.NETHER : Level.OVERWORLD;
                var center = new BlockPos(open ? 0 : 56, nether ? 176 : 89, 0);
                server.runOnServer(s -> {
                    var level = s.getLevel(dimension);
                    var p = s.getPlayerList().getPlayers().getFirst();
                    p.setGameMode(GameType.SPECTATOR);
                    p.teleportTo(level, center.getX()+1.5, center.getY()+16, -27.5, Set.of(),0,28,false);
                    var chest = SupplySite.build(level, kind, center);
                    check(level.getBlockState(chest).is(Blocks.CHEST), "supply chest at " + chest);
                    for (int step = 0; step <= (open ? 10 : 2); step++) {
                        var pos = open ? center.offset(-step,0,0) : center.offset(0,0,step);
                        check(!level.getBlockState(pos).isAir() && level.isEmptyBlock(pos.above())
                                && level.isEmptyBlock(pos.above(2)), "return path at " + pos);
                    }
                    check(level.isEmptyBlock(center.offset(-2,0,0)) == !open
                            && level.isEmptyBlock(center.offset(2,0,0)) == !open, "skid width");
                    System.out.println("[site19] " + kind + " " + level.dimension() + " chest=" + chest
                            + " clear path, wide=" + open);
                });
                client.waitFor(mc -> mc.level != null && mc.level.dimension().equals(dimension)
                        && mc.player != null && Math.abs(mc.player.getX() - center.getX() - 1.5) < .01);
                client.waitTicks(6);
                world.getConnection().waitForChunksRender();
                client.runOnClient(mc -> {
                    mc.gui.hud.getChat().clearMessages(false);
                    mc.gui.toastManager().clear();
                });
                shot(client, "site-" + kind.name());
                if (kind == YARD) yard(client, world, center);
            }
        }
        System.out.println("[site19] PASS");
    }

    private static void yard(ClientGameTestContext client, TestSingleplayerContext world, BlockPos center) {
        var server = world.getServer();
        incoming(client, world, "approach", 10);
        FogCheck.camera(world, client, -9.5,90,.5,-90,9);
        incoming(client, world, "return", 11);
        FogCheck.camera(world, client, 1.5,105,-27.5,0,28);
        for (boolean up : new boolean[]{false, true}) {
            for (int step=1; step<=8; step++) {
                int n = step;
                server.runOnServer(s -> SupplySite.quake(s.overworld(), center, up, n));
                client.waitTicks(4);
            }
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                check(level.isEmptyBlock(center.offset(11,-11,0)), "depth of rift");
                check(level.getBlockState(center.offset(-14,up ? 9 : 1,12)).is(Blocks.BRICKS), "building");
                check(level.getBlockState(center.offset(-8,up ? 9 : 1,9)).is(Blocks.OAK_LOG), "tree");
                check(level.getBlockState(center.offset(-11,1,0)).is(Blocks.CHEST), "chest after quake");
            });
            world.getConnection().waitForChunksRender();
            shot(client, up ? "site-uplift" : "site-rift");
        }
        // Keep the same approach camera. Show the lost site last so neither
        // the return walk nor the two ground changes are hidden by this wave.
        var lost = new BlackTide(115, 8, 93.3);
        server.runOnServer(s -> {
            var level = s.overworld();
            double lowest = Double.POSITIVE_INFINITY;
            for (int x = -2; x <= 2; x++) for (int z = -3; z <= 3; z++) {
                if (Math.abs(x) != 2 && z != 0) continue;
                var h = center.offset(x,0,z);
                check(level.getBlockState(h).is(Blocks.CONCRETE.white()), "missing H at " + h);
                lowest = Math.min(lowest, lost.height(h.getX()+.5, h.getZ()+.5));
            }
            check(lowest > center.getY()+1, "H still above the fog");
            var marker = center.offset(-13,5,0);
            check(level.getBlockState(marker).is(Blocks.CONCRETE.orange()), "missing orange marker");
            double fog = lost.height(marker.getX()+.5, marker.getZ()+.5);
            check(fog < marker.getY(), "marker under the fog");
            System.out.println("[site19] lost: H fog min=" + lowest + " marker fog=" + fog);
            FogSync.show(level, lost, null);
        });
        client.waitTicks(3);
        shot(client, "site-lost");
    }

    private static void incoming(ClientGameTestContext client, TestSingleplayerContext world, String name, long tick) {
        world.getServer().runOnServer(s -> FogSync.show(s.overworld(), new BlackTide(tick, -6, 92), null));
        client.waitTicks(3);
        shot(client, "site-" + name);
    }
}
