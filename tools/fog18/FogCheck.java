package dev.beijong.mcblack.checks;

import dev.beijong.mcblack.BlackTide;
import dev.beijong.mcblack.FogSync;
import java.util.Set;
import javax.imageio.ImageIO;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class FogCheck implements FabricClientGameTest {
    private static final BlackTide.Beam LIGHT = new BlackTide.Beam(.5, 104, -11.5, 0, -14, 12);

    @Override public void runTest(ClientGameTestContext client) {
        try (var world = client.worldBuilder().adjustSettings(w -> w.setAllowCommands(true)).create()) {
            world.getConnection().waitForChunksDownload();
            var server = world.getServer();
            server.runOnServer(s -> {
                s.setDifficulty(Difficulty.NORMAL, true);
                s.overworld().players().getFirst().setGameMode(GameType.SPECTATOR);
                build(s.overworld());
            });
            camera(world, client, .5, 104, -11.5, 0, 49);
            world.getConnection().waitForChunksRender();
            server.runOnServer(s -> {
                var level = s.overworld();
                check(FogSync.lit(level, LIGHT, .5, 91, .5), "open target");
                check(LIGHT.contains(3.5, 91, .5) && !FogSync.lit(level, LIGHT, 3.5, 91, .5), "wall shadow");
                check(!FogSync.lit(level, LIGHT, -10, 91, .5), "outside beam");
                System.out.println("[fog18] open=true shadow=false outside=false");
            });
            send(world, client, 100, null);
            Path dark = shot(client, "dark");
            send(world, client, 101, LIGHT);
            Path lit = shot(client, "air");
            camera(world, client, .5, 90, -3.5, 0, 14);
            send(world, client, 102, LIGHT);
            shot(client, "ground");
            camera(world, client, 3.5, 92, 4.5, 180, 36);
            send(world, client, 103, LIGHT);
            shot(client, "behind-wall");
            camera(world, client, .5, 104, -11.5, 0, 49);
            send(world, client, 110, LIGHT);
            shot(client, "before-move");
            var side = new BlackTide.Beam(.5, 104, -11.5, -11, -14, 14);
            for (int elapsed : new int[]{1,20,40}) {
                send(world, client, 110 + elapsed, side);
                shot(client, "after-" + elapsed);
            }
            check(warm(lit) > warm(dark) + 1000, "no visible spotlight");
        }
        System.out.println("[fog18] PASS");
    }

    static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static void build(ServerLevel level) {
        for (int x = -16; x <= 16; x++) for (int z = -16; z <= 22; z++) {
            level.setBlock(new BlockPos(x, 89, z), Blocks.STONE.defaultBlockState(), 2);
        }
        level.setBlock(new BlockPos(0,89,0), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(new BlockPos(3,89,0), Blocks.DIAMOND_BLOCK.defaultBlockState(), 2);
        for (int x = 1; x <= 5; x++) for (int y = 90; y <= 95; y++) {
            level.setBlock(new BlockPos(x,y,-2), Blocks.BRICKS.defaultBlockState(), 2);
        }
        for (int row=0; row<4; row++) for (int i=0; i<7; i++) {
            var mob = new Zombie(level);
            mob.snapTo(-5.5 + i * 2, 90, 1.5 + row * 2.5, 180, 0);
            mob.setItemSlot(EquipmentSlot.HEAD, Items.IRON_HELMET.getDefaultInstance());
            mob.setPersistenceRequired();
            level.addFreshEntity(mob);
        }
    }

    static void camera(TestSingleplayerContext world, ClientGameTestContext client,
                               double x, double y, double z, float yaw, float pitch) {
        world.getServer().runOnServer(s -> {
            var level = s.overworld();
            level.players().getFirst().teleportTo(level, x,y,z, Set.of(),yaw,pitch,false);
        });
        client.waitTicks(6);
        System.out.println("[fog18] eye " + client.computeOnClient(mc -> mc.player.getEyePosition()));
    }

    private static void send(TestSingleplayerContext world, ClientGameTestContext client, long tick,
                             BlackTide.Beam beam) {
        world.getServer().runOnServer(s -> FogSync.show(s.overworld(), new BlackTide(tick, 12, 93), beam));
        client.waitTicks(3);
    }

    static Path shot(ClientGameTestContext client, String name) {
        var path = client.takeScreenshot(TestScreenshotOptions.of(name).withSize(960, 540).disableCounterPrefix());
        System.out.println("[fog18] " + name + " " + path);
        return path;
    }

    private static int warm(Path path) {
        try {
            var image = ImageIO.read(path.toFile());
            int pixels = 0;
            for (int y=0; y<image.getHeight(); y++) for (int x=0; x<image.getWidth(); x++) {
                int rgb = image.getRGB(x,y);
                if ((rgb >> 16 & 255) > (rgb & 255) + 26) pixels++;
            }
            System.out.println("[fog18] " + path.getFileName() + " amber=" + pixels);
            return pixels;
        } catch (Exception ex) {
            throw new AssertionError(ex);
        }
    }
}
