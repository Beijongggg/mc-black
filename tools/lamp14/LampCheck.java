package dev.beijong.mcblack;

import java.nio.file.Path;
import javax.imageio.ImageIO;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class LampCheck implements FabricClientGameTest {
    private final List<ScriptCrew> crew = new ArrayList<>();
    private ClientGameTestContext client;
    private TestServerContext server;
    private UUID id;
    private int leaked;
    private volatile int frames;
    private int pursuitTick;
    private float previousHealth;
    private boolean hitInLight;

    @Override public void runTest(ClientGameTestContext context) {
        client = context;
        LevelExtractionEvents.END_EXTRACTION.register(event -> frames++);
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            crew.forEach(ScriptCrew::tickConnection);
            if (pursuitTick == 0 || crew.isEmpty()) return;
            pursuitTick++;
            var hanger = crew.get(4).player();
            if (hanger.getHealth() < previousHealth && hanger.getLastHurtByMob() instanceof Zombie attacker
                    && lit(4) && FogSync.lit(s.overworld(), sortie().beam(),
                    attacker.getX(), attacker.getY()+1, attacker.getZ())) {
                hitInLight = true;
                System.out.println("[lamp14] zombie hit in light hp=" + previousHealth + " -> " + hanger.getHealth());
            }
            previousHealth = hanger.getHealth();
        });
        try (var world = client.worldBuilder().adjustSettings(w -> w.setAllowCommands(true)).create()) {
            server = world.getServer();
            world.getConnection().waitForChunksDownload();
            id = client.computeOnClient(mc -> mc.player.getUUID());
            try {
                server.runOnServer(s -> {
                    for (int i=1; i<=6; i++) crew.add(ScriptCrew.join(s, i));
                });
                command("start");
                server.runOnServer(s -> s.overworld().getPlayerByUUID(id).teleportTo(-7.5, 159, 4.5));
                client.waitTicks(5);
                client.getInput().pressKey(o -> o.keyHotbarSlots[8]);
                client.getInput().lookAt(Helipad.DECK.offset(-2, 1, 3));
                shot("parked");
                server.runOnServer(s -> s.overworld().getPlayerByUUID(id).teleportTo(-4.5, 159, 2.5));
                client.waitTicks(5);
                command("assemble");
                command("copilot");
                server.runOnServer(s -> {
                    for (int i=0; i<4; i++) crew.get(i).command(s, i==0 ? "pilot" : "board");
                    crew.getFirst().player().setYRot(0);
                    crew.getFirst().command(s, "lamp");
                    check(!sortie().flight.lampOn(), "pilot cannot turn lamp on");
                });
                client.getInput().lookAt(90, 24);
                command("lamp");
                check(server.computeOnServer(s -> sortie().flight.lampOn()), "copilot toggles lamp");
                check(client.computeOnClient(mc -> {
                    for (var entity : mc.level.entitiesForRendering()) {
                        if (entity instanceof Display.BlockDisplay part && part.blockRenderState() != null) {
                            var state = part.blockRenderState().blockState();
                            if (state.is(Blocks.REDSTONE_LAMP) && state.getValue(BlockStateProperties.LIT)) return true;
                        }
                    }
                    return false;
                }), "lit lamp on assembled helicopter");
                shot("idle");
                rescue();
            } finally {
                server.runOnServer(s -> {
                    crew.forEach(bot -> bot.disconnect(s));
                    crew.clear();
                });
            }
        }
        check(leaked < 100, "no broad sky holes below the fog line");
        System.out.println("[lamp14] PASS");
    }

    private void compareFuel(boolean airborne) {
        server.runOnServer(s -> {
            var sortie = sortie();
            var flight = sortie.flight;
            check(flight.airborne() == airborne && flight.lampOn(), "steady state airborne=" + airborne);
            var position = flight.position();
            var copilot = sortie.player(id);
            int start = flight.fuelHeat();
            for (int i=0; i<20; i++) sortie.tick();
            int lit = start - flight.fuelHeat();
            sortie.lamp(copilot);
            start = flight.fuelHeat();
            for (int i=0; i<20; i++) sortie.tick();
            int dark = start - flight.fuelHeat();
            check(dark == (airborne ? 800 : 200) && lit * 10 == dark * 13,
                    "20 ticks dark=" + dark + " lit=" + lit);
            check(position.equals(flight.position()), "stationary");
            sortie.lamp(copilot);
        });
    }

    private void rescue() {
        compareFuel(false);
        server.runOnServer(s -> {
            var level = s.overworld();
            var beam = sortie().beam();
            System.out.println("[lamp14] idle beam " + beam);
            check(FogSync.lit(level, beam, -6.5, 160, 3.5), "lit ground at idle");
            var wall = new BlockPos(-5,160,3);
            level.setBlockAndUpdate(wall, Blocks.BRICKS.defaultBlockState());
            check(!FogSync.lit(level, beam, -6.5, 160, 3.5), "solid wall casts a shadow");
            level.setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
            crew.getFirst().verticalInput(true, false);
        });
        client.waitTicks(72);
        server.runOnServer(s -> crew.getFirst().verticalInput(false, false));
        client.waitTicks(4);
        compareFuel(true);
        // Relocate only after actual lift. Reuse the first yard built by /black start.
        server.runOnServer(s -> {
            s.setDifficulty(Difficulty.NORMAL, true);
            sortie().flight.relocate(new Flight.Point(4.5,139,190.5));
            crew.getFirst().command(s, "ladder");
            crew.get(4).player().teleportTo(1.5, 125, 190.5);
            crew.get(5).player().teleportTo(-13.5, 125, 197.5);
        });
        client.waitFor(mc -> mc.level.getBlockState(new BlockPos(0,124,190)).is(Blocks.CONCRETE.white()), 200);
        client.waitTicks(24);
        look(1.5, 126, 190.5);
        shot("ladder-clear");
        server.runOnServer(s -> {
            var sortie = sortie();
            var foot = sortie.ladder.foot();
            check(sortie.flight.aboard() == 5 && sortie.flight.yaw() == 0, "five airborne, steady heading");
            System.out.println("[lamp14] foot " + foot + " beam " + sortie.beam());
            check(lit(4) && !lit(5), "ladder team member lit");
            crew.get(4).player().teleportTo(foot.x(), foot.y(), foot.z());
            crew.get(4).verticalInput(true, false);
        });
        client.waitTicks(3);
        server.runOnServer(s -> {
            crew.get(4).verticalInput(false, false);
            var sortie = sortie();
            check(sortie.climbing(crew.get(4).player().getUUID()) && sortie.flight.aboard() == 5, "hanging outside");
            sortie.pursuit.reset();
            for (int i=0; i<1880; i++) sortie.pursuit.advance(Chase.OVERWORLD, true);
            for (int i=0; i<80; i++) sortie.pursuit.tick(sortie, sortie.beam());
            pursuitTick = 1960;
            previousHealth = 20;
            check(crew.get(4).player().getHealth() == 20 && crew.get(5).player().getHealth() < 20,
                    "80 ticks in fog, lit hanger 20 hp, corner hurt");
        });
        // Advancing the fog clock alone doesn't tick pathfinding. Let pursuers run
        // under normal AI while the copilot holds the light over the ladder.
        int firstFrame = frames;
        long start = System.nanoTime();
        client.waitTicks(40);
        int inbound = scan("ladder");
        server.runOnServer(s -> check(sortie().status().contains("急撤 Crew6"), "corner named before sweep"));
        look(-13.5, 126, 197.5);
        int street = scan("corner");
        server.runOnServer(s -> check(!lit(4) && lit(5) && sortie().status().contains("灯下急撤 Crew6"),
                "corner team member lit and still at risk"));
        look(-2.5,130,168.5);
        scan("ridge");
        server.runOnServer(s -> check(sortie().flight.yaw() == 0 && !lit(4) && !lit(5),
                "ridge, nobody lit, heading unchanged"));
        look(1.5,126,190.5);
        int back = scan("ladder-back");
        var ground = server.computeOnServer(s -> crew.get(5).player().getUUID());
        client.runOnClient(mc -> mc.setCameraEntity(mc.level.getPlayerByUUID(ground)));
        shot("ground");
        client.runOnClient(mc -> mc.setCameraEntity(mc.player));
        client.waitTicks(20);
        int approach = scan("approach");
        System.out.println("[lamp14] scripted sweep extracted frames=" + (frames-firstFrame)
                + " elapsedMs=" + (System.nanoTime()-start)/1_000_000);
        check(inbound > 0 && street > 0 && back > 0 && approach > 0, "incoming at both rescues");
        server.runOnServer(s -> {
            pursuitTick = 0;
            check(hitInLight, "attacker and hanging target lit at impact");
            var hanger = crew.get(4).player();
            check(lit(4) && hanger.getHealth() < 20 && hanger.getLastHurtByMob() instanceof Zombie,
                    "wounded hanger under light, last attacker a zombie");
            deadlines();
        });

    }

    // The server thread batches pursuit steps, so no regeneration or unrelated zombie
    // hit can change either health measurement while the two deadlines are compared.
    private void deadlines() {
        var sortie = sortie();
        var copilot = sortie.player(id);
        var hanging = crew.get(4).player();
        var fresh = crew.get(2).player();
        check(sortie.climbing(hanging.getUUID()) && lit(4), "still hanging in beam");
        sortie.pursuit.reset();
        for (int i=0; i<1880; i++) sortie.pursuit.advance(Chase.OVERWORLD, true);
        sortie.lamp(copilot);
        for (int i=0; i<120; i++) sortie.pursuit.tick(sortie, sortie.beam());
        check(hanging.getHealth() < 20 && hanging.isAlive(), "hanging does not protect from six seconds of fog");
        var injury = hanging.getHealth();
        sortie.lamp(copilot);
        sortie.leave(fresh);
        fresh.teleportTo(1.5, 125, 190.5);
        check(lit(2) && lit(4), "beam covers fresh and previously exposed people");
        for (int i=0; i<100; i++) sortie.pursuit.tick(sortie, sortie.beam());
        check(hanging.getHealth() == injury && fresh.getHealth() == 20, "five seconds of light preserve injury");
        copilot.setXRot(0);
        copilot.setYRot(90);
        check(!lit(2) && !lit(4), "beam moved away");
        for (int i=1; i<=200; i++) {
            sortie.pursuit.tick(sortie, sortie.beam());
            switch (i) {
                case 79 -> check(hanging.isAlive(), "+79 hanging alive");
                case 80 -> check(!hanging.isAlive(), "+80 hanging dead");
                case 99 -> check(fresh.getHealth() == 20, "+99 fresh hp 20");
                case 100 -> check(fresh.getHealth() == 18, "+100 fresh hp 18");
                case 199 -> check(fresh.isAlive(), "+199 fresh alive");
                case 200 -> check(!fresh.isAlive(), "+200 fresh dead");
            }
        }
    }

    private boolean lit(int index) {
        var player = crew.get(index).player();
        return FogSync.lit(sortie().level, sortie().beam(), player.getX(), player.getY()+1, player.getZ());
    }

    private int scan(String name) {
        shot(name);
        return server.computeOnServer(s -> {
            var all = s.overworld().getEntitiesOfClass(Zombie.class, new AABB(new BlockPos(0,124,190)).inflate(34));
            var lit = all.stream().filter(z -> FogSync.lit(s.overworld(), sortie().beam(), z.getX(), z.getY()+1, z.getZ())).toList();
            var target = crew.get(name.equals("corner") ? 5 : 4).player();
            int incoming = (int) lit.stream().filter(z -> z.isAlive() && z.getTarget() == target
                    && z.distanceToSqr(target.getX(), target.getY(), target.getZ()) <= 36).count();
            // Reproject only the present beam over live footing. This excludes old
            // openings, camera cropping and depth rejection. It does not count mobs.
            var sweep = new FogField();
            sweep.receive(Chase.OVERWORLD.after(pursuitTick), sortie().beam());
            int ranks = FogClient.drawRanks(sweep, s.overworld(), new YardQuake(false).center(), new ArrayList<>());
            System.out.println("[lamp14] " + name + " hp=" + crew.get(4).player().getHealth() + "/" +
                    crew.get(5).player().getHealth() + " zombies=" + all.size() + " lit=" + lit.size()
                    + " incoming=" + incoming + " distantCandidates=" + ranks + " locations=" + lit.stream().map(z -> z.blockPosition().toShortString()).toList());
            if (name.equals("corner") || name.equals("ridge")) check(ranks > 0, "distant line on " + name);
            else check(ranks == 0, "real mobs only in ladder beam");
            return incoming;
        });
    }

    private void look(double x, double y, double z) {
        client.runOnClient(mc -> {
            var d = new Vec3(x,y,z).subtract(mc.player.getEyePosition());
            mc.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
            mc.player.setXRot((float) Math.toDegrees(Math.atan2(-d.y, Math.hypot(d.x, d.z))));
        });
        client.waitTicks(4);
    }

    private static Sortie sortie() { return BlackEscape.current(); }

    private void shot(String name) {
        client.runOnClient(mc -> {
            mc.gui.hud.getChat().clearMessages(true);
            mc.gui.toastManager().clear();
        });
        client.waitTicks(5);
        var path = client.takeScreenshot(name);
        System.out.println("[lamp14] " + path);
        if (name.equals("corner") || name.equals("ridge")) leaked = Math.max(leaked, sky(path));
    }

    // Both 854x480 shots look down at the back of the rescue site. This patch
    // lies below the skyline, beyond the team, inside the swept area.
    private static int sky(Path path) {
        try {
            var image = ImageIO.read(path.toFile());
            int pixels = 0;
            for (int y=175; y<215; y++) for (int x=380; x<475; x++) {
                int rgb = image.getRGB(x,y);
                int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
                if (b >= 205 && g > 160 && b > r + 40) pixels++;
            }
            System.out.println("[lamp14] " + path.getFileName() + " sky=" + pixels + "/3800");
            return pixels;
        } catch (java.io.IOException ex) {
            throw new AssertionError(ex);
        }
    }

    private void command(String action) {
        client.runOnClient(mc -> mc.getConnection().sendCommand("black " + action));
        client.waitTicks(8);
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        System.out.println("[lamp14] " + message);
    }
}
