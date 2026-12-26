package dev.beijong.mcblack;

import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** Accelerate only the pursuit clock. Vanilla AI and all actual hits run on the integrated server. */
public final class TideCheck implements FabricClientGameTest {
    private final Pursuit pursuit = new Pursuit();
    private volatile int warnings;
    private volatile int breaths;
    private static final BlockPos YARD = new BlockPos(0,124,190);
    private static final BlockPos HILL = new BlockPos(8,139,420);
    private static final Flight.Point DECK = new Flight.Point(.5, 139, 190.5);
    private static final BlackTide.Beam LIGHT = new BlackTide.Beam(.5,145,190.5,0,-1,0);

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        System.out.println("[tide13] " + message);
    }

    private static void shot(ClientGameTestContext client, String name) {
        client.waitTicks(5);
        client.takeScreenshot(TestScreenshotOptions.of(name).withSize(854,480).disableCounterPrefix());
    }

    private static void move(ServerLevel level, double x, double y, double z, float pitch) {
        level.players().getFirst().teleportTo(level, x, y, z, Set.of(), 0, pitch, true);
    }

    @Override public void runTest(ClientGameTestContext client) {
        try (var world = client.worldBuilder().adjustSettings(w -> w.setAllowCommands(true)).create()) {
            var server = world.getServer();
            world.getConnection().waitForChunksDownload();
            client.runOnClient(mc -> mc.getSoundManager().addListener((sound,event,radius,relative) -> {
                switch (sound.getIdentifier().getPath()) {
                    case "entity.warden.dig" -> warnings++;
                    case "entity.player.breath" -> breaths++;
                }
            }));
            server.runOnServer(s -> {
                s.setDifficulty(Difficulty.NORMAL, true);
                s.overworld().players().getFirst().setGameMode(GameType.SPECTATOR);
            });
            for (var yard : new BlockPos[]{HILL, YARD}) {
                boolean rising = yard.equals(HILL);
                var point = new Flight.Point(yard.getX(), 160, yard.getZ());
                String label = rising ? "rise" : "rift";
                server.runOnServer(s -> {
                    var level = s.overworld();
                    move(level, yard.getX() + (rising ? -9 : 8), yard.getY()+21, yard.getZ()-15, 46);
                    SupplySite.build(level, SupplySite.Kind.YARD, yard);
                });
                for (int i=0; i<50; i++) {
                    client.waitTicks(3);
                    if (client.computeOnClient(mc -> mc.level.getBlockState(yard).is(Blocks.CONCRETE.white()))) break;
                }
                check(client.computeOnClient(mc -> mc.level.getBlockState(yard).is(Blocks.CONCRETE.white())),
                        label+" yard visible on client");
                world.getConnection().waitForChunksRender();
                server.runOnServer(s -> {
                    var level = s.overworld();
                    for (int i=0; i<40; i++) pursuit.tick(level, point, true, null);
                    check(!level.getBlockState(yard.offset(11,0,0)).isAir() &&
                            level.getBlockState(yard.offset(-8,1,9)).is(Blocks.OAK_LOG), label+" warning intact");
                });
                shot(client, label+"-before");
                check(warnings >= (rising ? 1 : 2), label+" warning sound before movement");
                server.runOnServer(s -> {
                    var level = s.overworld();
                    for (int i=0; i<30; i++) pursuit.tick(level, point, true, null);
                    check(rising ? level.getBlockState(yard.offset(-8,9,9)).is(Blocks.OAK_LOG)
                            && level.getBlockState(yard.offset(-14,9,12)).is(Blocks.BRICKS)
                            : level.getBlockState(yard.offset(11,-10,0)).isAir(), label+" terrain changed");
                });
                shot(client,label+"-after");
            }
            for (int seconds : new int[]{76, 85, 106}) {
                server.runOnServer(s -> {
                    pursuit.reset();
                    for (int i=1; i<seconds*20; i++) pursuit.advance(Chase.OVERWORLD,true);
                    pursuit.tick(s.overworld(), DECK, true, null);
                });
                shot(client,"tide-"+seconds);
            }
            server.runOnServer(s -> {
                var level = s.overworld();
                move(level, .5,125,190.5,0);
                var player = level.players().getFirst();
                player.setGameMode(GameType.SURVIVAL);
                pursuit.reset();
                for (int i=0; i<2000; i++) pursuit.advance(Chase.OVERWORLD,true);
                for (int i=0; i<120; i++) pursuit.tick(level, DECK, true, LIGHT);
                var zombies = level.getEntitiesOfClass(Zombie.class, new AABB(YARD).inflate(34));
                check(zombies.size() >= 20 && zombies.size() <= 32, "zombies=" + zombies.size());
                System.out.println("[tide13] spawns " + zombies.stream().map(z -> z.blockPosition().toShortString()).distinct().toList());
                check(zombies.stream().anyMatch(z -> z.getZ()<165)
                    && zombies.stream().anyMatch(z -> z.getZ()>200 && z.getX()< -8), "ridge and corner");
                check(player.getHealth()==20, "lit hp=20");
            });
            shot(client, "ground");
            boolean hit = false;
            for (int i=0; i<90 && !hit; i++) {
                client.waitTicks(2);
                hit = server.computeOnServer(s -> {
                    var level = s.overworld();
                    pursuit.tick(level, DECK, true, LIGHT);
                    var p = level.players().getFirst();
                    return p.getHealth() < 20 && p.getLastHurtByMob() instanceof Zombie
                            && FogSync.lit(level, LIGHT,p.getX(),p.getY()+1,p.getZ());
                });
            }
            check(hit,"zombie hit in light");
            server.runOnServer(s -> pursuit.reset());
            client.waitTicks(30);
            server.runOnServer(s -> {
                var level = s.overworld();
                pursuit.reset();
                var p = level.players().getFirst();
                p.setHealth(20);
                move(level,.5,125,190.5,0);
                for (int i=0; i<2000; i++) pursuit.advance(Chase.OVERWORLD,true);
                for (int i=0; i<59; i++) pursuit.tick(level, DECK, true, null);
                check(p.getHealth()==20,"59 ticks hp=20");
                pursuit.tick(level, DECK, true, null);
                check(p.getHealth()<20,"60 ticks hp=" + p.getHealth());
                for (int i=60; i<159; i++) pursuit.tick(level, DECK, true, null);
                check(p.isAlive(),"159 ticks alive");
                pursuit.tick(level, DECK, true, null);
                check(!p.isAlive(),"160 ticks dead");
                pursuit.reset();
            });
            client.waitTicks(6);
            check(breaths > 0, "received breath sounds=" + breaths);
            System.out.println("[tide13] PASS");
        }
    }
}
