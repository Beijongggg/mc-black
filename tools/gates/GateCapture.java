package dev.beijong.mcblack;

import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.level.block.Blocks;

/** Takes real client frames in a disposable flat world. No flight or multiplayer is simulated here. */
public final class GateCapture implements FabricClientGameTest {
    private ClientGameTestContext client;
    private TestSingleplayerContext world;
    private int start;
    private String gate;

    @Override
    public void runTest(ClientGameTestContext context) {
        client = context;
        try (var singleplayer = client.worldBuilder()
                .adjustSettings(c -> c.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE)).create()) {
            world = singleplayer;
            client.runOnClient(mc -> {
                mc.options.fov().set(62);
                mc.options.gamma().set(.85);
                mc.options.particles().set(ParticleStatus.ALL);
                mc.options.renderDistance().set(10);
                mc.options.entityDistanceScaling().set(2.0);
            });
            command("time set 13100");
            command("gamemode spectator");
            begin("nether", "0.5 181 -48 0 7");
            command("tp @s 25.5 161 -73 19 -12");
            snapshot(32, "ridge");
            command("tp @s 0.5 181 -48.0 0 7");
            snapshot(47, "lit");
            command("tp @s 0.5 181 -65 0 10");
            snapshot(65, "rift");
            snapshot(105, "parting");
            snapshot(156, "open");
            command("tp @s 7.5 179 -26 15 7");
            snapshot(176, "near");
            checkCorridor(0);
            String front = (GateDemo.RING_X + .5) + " 177 -46 0 7";
            String deck = (GateDemo.RING_X + .5) + " 161 -7.5 0 15";
            begin("end", front);
            command("tp @s " + front);
            snapshot(23, "locked");
            command("tp @s " + deck);
            snapshot(36, "empty");
            snapshot(60, "one");
            snapshot(92, "two");
            command("tp @s " + front);
            snapshot(110, "before-last");
            snapshot(148, "eclipse");
            snapshot(196, "open");
            command("tp @s " + deck);
            snapshot(220, "three");
            checkCorridor(GateDemo.RING_X);
            command("tp @s " + (GateDemo.RING_X + 4.5) + " 174 -23 10 -4");
            snapshot(238, "near");
            command("tp @s " + (GateDemo.RING_X + .5) + " 182 -78 0 6");
            snapshot(260, "basin");
        }
    }

    private int tick() {
        return world.getServer().computeOnServer(MinecraftServer::getTickCount);
    }

    private void command(String command) {
        client.runOnClient(mc -> mc.player.connection.sendCommand(command));
        world.getConnection().waitForServerboundPackets();
    }

    private void begin(String name, String camera) {
        gate = name;
        command("tp @s " + camera);
        client.waitTicks(35);
        client.runOnClient(mc -> {
            if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
        });
        command("gate20 " + gate);
        start = tick();
    }

    private void snapshot(int target, String name) {
        int left = target - (tick() - start);
        if (left > 0) client.waitTicks(left);
        String file = gate + "-" + String.format("%03d", tick() - start) + "-" + name;
        client.takeScreenshot(TestScreenshotOptions.of(file)
                .withSize(1280, 720).withDestinationDir(Path.of("gate-capture").toAbsolutePath()));
    }

    private void checkCorridor(int x) {
        boolean clear = world.getServer().computeOnServer(server -> {
            var level = server.overworld();
            if (x == 0 && !level.getBlockState(new BlockPos(18, 176, 0)).is(Blocks.OBSIDIAN)) return false;
            if (x != 0) {
                for (int dx : new int[]{-3, 0, 3}) {
                    if (!level.getBlockState(new BlockPos(x + dx, 161, -3)).is(Blocks.SEA_LANTERN)) return false;
                }
            }
            for (var pos : BlockPos.betweenClosed(x - 12, 167, -12, x + 12, 185, 12)) {
                if (!level.isEmptyBlock(pos)) return false;
            }
            return true;
        });
        if (!clear) throw new AssertionError(gate + " missing, unlit, or obstructed");
    }
}
