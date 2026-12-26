package dev.beijong.mcblack.checks;

import dev.beijong.mcblack.Airframe;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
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
            int count = client.computeOnClient(mc -> {
                int nearby = 0;
                for (var e : mc.level.entitiesForRendering()) if (e instanceof Zombie && e.getY() >= 89) nearby++;
                return nearby;
            });
            System.out.println("[fog18] client zombies=" + count);
            check(count >= 24, "missing crowd");
            send(world, client, 100, null);
            Path dark = shot(client, "dark");
            send(world, client, 101, LIGHT);
            Path lit = shot(client, "air");
            camera(world, client, .5, 90, -3.5, 0, 14);
            send(world, client, 101, LIGHT);
            check(gold(shot(client, "ground"), 284), "missing ground marker");
            camera(world, client, 3.5, 92, 4.5, 180, 36);
            send(world, client, 101, LIGHT);
            shot(client, "behind-wall");
            camera(world, client, .5, 104, -11.5, 0, 49);
            send(world, client, 110, LIGHT);
            shot(client, "before-move");
            var side = new BlackTide.Beam(.5, 104, -11.5, -11, -14, 14);
            for (int elapsed : new int[]{1,20,40}) {
                send(world, client, 110 + elapsed, side);
                var moved = shot(client, "after-" + elapsed);
                check(gold(moved,258) == (elapsed < 40), "unexpected fog at +" + elapsed);
            }
            check(warm(lit) > warm(dark) + 1000, "no visible spotlight");
            check(!gold(dark,258) && gold(lit,258), "gold must emerge under light");
            copilot(world, client);
            attack(world, client);
        }
        System.out.println("[fog18] PASS");
    }

    // Static starter airframe. Check the actual block silhouette from the proposed
    // leaning position without starting a sortie or simulating seat controls.
    private static void copilot(TestSingleplayerContext world, ClientGameTestContext client) {
        var deck = new BlockPos(3,104,-14);
        world.getServer().runOnServer(s -> {
            for (var part : Airframe.parts()) {
                var block = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(part.block()));
                s.overworld().setBlock(deck.offset(part.x(),part.y(),part.z()), block.defaultBlockState(),
                        Block.UPDATE_CLIENTS);
            }
        });
        camera(world, client, 3.5 + BlackTide.Beam.LEAN_X, 104, -11.5, 1.4f, 51);
        world.getConnection().waitForChunksRender();
        send(world, client, 101, LIGHT);
        check(gold(shot(client, "copilot"),248), "deck hides marker");
    }

    // Let vanilla AI and combat decide the hit. Neither health nor damage is scripted.
    private static void attack(TestSingleplayerContext world, ClientGameTestContext client) {
        camera(world, client, -.5, 90, -3.5, 0, 6);
        send(world, client, 200, LIGHT);
        var server = world.getServer();
        float before = server.computeOnServer(s -> {
            var level = s.overworld();
            var player = level.players().getFirst();
            player.setGameMode(GameType.SURVIVAL);
            check(FogSync.lit(level, LIGHT, player.getX(), player.getY()+1, player.getZ()), "lit before hit");
            var attacker = new Zombie(level);
            attacker.snapTo(-.5,90,.65,180,0);
            attacker.setItemSlot(EquipmentSlot.HEAD, Items.IRON_HELMET.getDefaultInstance());
            level.addFreshEntity(attacker);
            attacker.setTarget(player);
            System.out.println("[fog18] survival at " + player.position() + " lit=true hp=" + player.getHealth());
            return player.getHealth();
        });
        client.waitTicks(3);
        shot(client, "survival");
        for (int tick = 201; tick <= 280; tick++) {
            send(world, client, tick, LIGHT);
            boolean hit = server.computeOnServer(s -> {
                var level = s.overworld();
                var player = level.players().getFirst();
                if (player.getHealth() >= before) return false;
                check(player.getLastHurtByMob() instanceof Zombie, "expected a zombie hit");
                var attacker = player.getLastHurtByMob();
                check(FogSync.lit(level, LIGHT, player.getX(), player.getY()+1, player.getZ()), "lit after hit");
                check(FogSync.lit(level, LIGHT, attacker.getX(), attacker.getY()+1, attacker.getZ()), "attacker lit");
                System.out.println("[fog18] victim=" + player.position() + " lit=true hp=" + player.getHealth()
                        + " zombie=" + attacker.position() + " lit=true");
                return true;
            });
            if (hit) {
                shot(client, "hit");
                return;
            }
        }
        throw new AssertionError("zombies never attacked in the beam");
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
        var path = client.takeScreenshot(TestScreenshotOptions.of(name).withSize(854, 480).disableCounterPrefix());
        System.out.println("[fog18] " + name + " " + path);
        return path;
    }

    // The three fixed cameras aim at the gold block. A small central region
    // tolerates texture variation, a single bright pixel cannot pass the check.
    private static boolean gold(Path path, int row) {
        try {
            var image = ImageIO.read(path.toFile());
            int pixels = 0;
            for (int y=row-3; y<=row+3; y++) for (int x=421; x<=432; x++) {
                int rgb = image.getRGB(x,y);
                int red = rgb >> 16 & 255, green = rgb >> 8 & 255, blue = rgb & 255;
                if (red > 130 && green > blue + 46 && red > green) pixels++;
            }
            System.out.println("[fog18] " + path.getFileName() + " gold=" + pixels + "/84");
            return pixels >= 20;
        } catch (java.io.IOException ex) {
            throw new AssertionError(ex);
        }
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
