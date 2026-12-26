package dev.beijong.mcblack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** One sortie from five to seven. No boarding commands for either survivor. */
public final class PickupCheck implements FabricClientGameTest {
    private final List<ScriptCrew> crew = new ArrayList<>();
    private ClientGameTestContext client;
    private TestServerContext server;
    private Sortie craft;
    private volatile boolean warning;
    private volatile String hud = "";

    @Override public void runTest(ClientGameTestContext context) {
        client = context;
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> {
            if (msg.getString().contains("梯上还有")) warning = true;
            if (overlay) hud = msg.getString();
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> crew.forEach(ScriptCrew::tickConnection));
        try (var world = client.worldBuilder().adjustSettings(w -> w.setAllowCommands(true)).create()) {
            server = world.getServer();
            world.getConnection().waitForChunksDownload();
            try {
                server.runOnServer(s -> {
                    for (int i = 1; i <= 6; i++) crew.add(ScriptCrew.join(s, i));
                });
                command("start");
                command("assemble");
                command("copilot");
                server.runOnServer(s -> {
                    craft = BlackEscape.current();
                    for (int i = 0; i < 4; i++) crew.get(i).command(s, i == 0 ? "pilot" : "board");
                    crew.getFirst().player().setYRot(0);
                    crew.getFirst().verticalInput(true, false);
                });
                command("lamp");
                client.waitTicks(65);
                server.runOnServer(s -> {
                    crew.getFirst().verticalInput(false, false);
                    check(craft.flight.airborne() && craft.flight.aboard() == 5 && craft.flight.lampOn(),
                            "five lift with light " + craft.status());
                    check(crew.get(4).player().getY() == 159 && crew.get(5).player().getY() == 159,
                            "two left on pad");
                    s.setDifficulty(Difficulty.NORMAL, true);
                    craft.flight.relocate(new Flight.Point(.3, 139, 190.5));
                    crew.getFirst().command(s, "ladder");
                    crew.get(4).player().teleportTo(1.5, 125, 190.5);
                    crew.get(5).player().teleportTo(-13.5, 125, 197.5);
                });
                client.waitFor(mc -> mc.level.getBlockState(new BlockPos(0,124,190)).is(Blocks.CONCRETE.white()), 200);
                client.waitTicks(20);
                balance();
                swing();
                rescue();
            } finally {
                server.runOnServer(s -> {
                    crew.forEach(bot -> bot.disconnect(s));
                    crew.clear();
                });
            }
        }
        log("PASS");
    }

    private UUID id(int index) { return crew.get(index).player().getUUID(); }

    private double lean() { return craft.flight.world(-2,0,0).y() - craft.flight.world(2,0,0).y(); }
    private double trail() { return craft.ladder.foot().x() - craft.ladder.head().x(); }

    private void move(int count, int side) {
        for (int i = 1; i <= count; i++) {
            var p = crew.get(i).player();
            p.setYRot(0);
            p.setLastClientInput(new Input(false, false, side > 0, side < 0, false, true, false));
        }
        for (int i = 0; i < 84; i++) craft.tick();
        for (int i = 1; i <= count; i++) crew.get(i).player().setLastClientInput(Input.EMPTY);
        for (int i = 0; i < 50; i++) craft.tick();
        log(count + " walk side " + side + " lean " + lean() + " foot-head " + trail());
    }

    private void balance() {
        look(-2.5, 126, 190.5);
        server.runOnServer(s -> {
            move(3, 1);
            check(lean() > .2 && Math.abs(trail()) > 1, "left side dips, ladder follows");
        });
        shot("lean");
        server.runOnServer(s -> {
            move(1, -1);
            check(Math.abs(lean()) < .12 && Math.abs(trail()) < .5, "one crosses to trim");
        });
        shot("trim");
    }

    // Step the pilot inputs on the server so catch timing is measured in ticks,
    // independent of the render rate of the software client.
    private void swing() {
        server.runOnServer(s -> {
            double rest = trail();
            var pilot = crew.getFirst().player();
            pilot.setLastClientInput(new Input(false, false, true, false, false, false, false));
            for (int i = 0; i < 10; i++) craft.tick();
            pilot.setLastClientInput(Input.EMPTY);
            double lag = trail() - rest;
            double peak = 0;
            int caught = 0;
            for (int i = 1; i <= 65; i++) {
                craft.tick();
                peak = Math.max(peak, trail() - rest);
                if (peak > .6 && trail() < rest - .25) {
                    crew.get(4).verticalInput(true, false);
                    craft.tick();
                    crew.get(4).verticalInput(false, false);
                    if (craft.climbing(id(4))) { caught = i + 1; break; }
                }
            }
            log("lag " + lag + " peak " + peak + " return " + (trail() - rest) + " caught +" + caught
                    + " foot " + craft.ladder.foot() + " plane " + craft.flight.position());
            check(lag < -.7 && peak > .6 && caught > 0 && craft.flight.aboard() == 5, "caught return swing");
        });
        client.waitTicks(15); // Let the interpolated deck reach its new position before aiming.
        look(1.5, 126, 190.5);
        command("haul");
        check(warning, "client received occupied ladder warning");
        log("warning " + client.takeScreenshot("warning"));
    }

    private boolean lit(int index) {
        var p = crew.get(index).player();
        return FogSync.lit(craft.level, craft.beam(), p.getX(), p.getY()+1, p.getZ());
    }

    private int scan(String name) {
        shot(name);
        return server.computeOnServer(s -> {
            var mobs = s.overworld().getEntitiesOfClass(Zombie.class, new AABB(new BlockPos(0,124,190)).inflate(34));
            int lit = (int)mobs.stream().filter(z -> FogSync.lit(craft.level, craft.beam(), z.getX(), z.getY()+1, z.getZ())).count();
            log(name + " hp=" + crew.get(4).player().getHealth() + "/" + crew.get(5).player().getHealth()
                    + " zombies=" + mobs.size() + " lit=" + lit + " " + craft.status());
            return lit;
        });
    }

    private void rescue() {
        server.runOnServer(s -> {
            log("beam " + craft.beam() + " hanger " + crew.get(4).player().position() + " hanging " + craft.climbing(id(4)));
            check(craft.climbing(id(4)) && lit(4) && !lit(5), "still hanging under lamp");
            craft.pursuit.reset();
            for (int i = 0; i < 1880; i++) craft.pursuit.advance(Chase.OVERWORLD, true);
            for (int i = 0; i < 80; i++) craft.pursuit.tick(craft, craft.beam());
            check(crew.get(4).player().getHealth() == 20 && crew.get(5).player().getHealth() < 20, "lit and exposed");
        });
        client.waitTicks(40);
        int ladder = scan("ladder");
        look(-13.5, 126, 197.5);
        int corner = scan("corner");
        check(server.computeOnServer(s -> !lit(4) && lit(5)), "swept to Crew6");
        look(-2.5, 130, 168.5);
        int ridge = scan("ridge");
        check(server.computeOnServer(s -> craft.status().contains("回雾急撤 Crew6")), "closing over Crew6");
        look(1.5, 126, 190.5);
        int back = scan("ladder-back");
        check(ladder > 0 && corner > 0 && ridge > 0 && back > 0, "live zombies in all sweeps");
        var ground = server.computeOnServer(s -> id(5));
        client.runOnClient(mc -> mc.setCameraEntity(mc.level.getPlayerByUUID(ground)));
        shot("ground");
        client.runOnClient(mc -> mc.setCameraEntity(mc.player));
        server.runOnServer(s -> {
            var first = crew.get(4).player();
            check(lit(4) && first.getLastHurtByMob() instanceof Zombie && first.getHealth() < 20,
                    "lit and hurt by zombie");
            crew.get(4).verticalInput(true, false);
            var foot = craft.ladder.foot();
            // Shorten the run from the corner. Only jump input can grab the moving line.
            crew.get(5).player().teleportTo(foot.x(), foot.y(), foot.z());
        });
        client.waitTicks(18);
        server.runOnServer(s -> crew.get(5).verticalInput(true, false));
        client.waitTicks(6);
        server.runOnServer(s -> check(craft.climbing(id(4)) && craft.climbing(id(5)) && craft.flight.aboard() == 5,
                "both climbing " + craft.status()));
        shot("both");
        client.waitFor(mc -> hud.contains("6/7"), 100);
        server.runOnServer(s -> {
            check(craft.flight.aboard() == 6 && craft.flight.walking(id(4)) && craft.climbing(id(5)), "only Crew5 back");
            crew.get(4).verticalInput(false, false);
            crew.get(5).verticalInput(false, false);
        });
        shot("six");
        server.runOnServer(s -> crew.get(5).verticalInput(true, false));
        client.waitTicks(20);
        server.runOnServer(s -> {
            crew.get(5).verticalInput(false, false);
            check(craft.flight.aboard() == 7 && craft.flight.walking(id(5)) && !craft.climbing(id(5)), "Crew6 back");
            for (int i = 4; i <= 5; i++) {
                var p = crew.get(i).player();
                check(p.isAlive() && craft.player(id(i)) == p, "same survivor alive " + p.getScoreboardName() + " hp=" + p.getHealth());
            }
        });
        command("haul");
        check(hud.contains("7/7") && server.computeOnServer(s -> !craft.ladder.deployed()), "seven and hauled " + hud);
        shot("seven");
    }

    private void look(double x, double y, double z) {
        client.runOnClient(mc -> {
            var d = new Vec3(x,y,z).subtract(mc.player.getEyePosition());
            mc.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
            mc.player.setXRot((float) Math.toDegrees(Math.atan2(-d.y, Math.hypot(d.x, d.z))));
        });
        client.waitTicks(4);
    }

    private void shot(String name) {
        client.runOnClient(mc -> {
            mc.gui.hud.getChat().clearMessages(true);
            mc.gui.toastManager().clear();
        });
        client.waitTicks(5);
        log(name + " " + client.takeScreenshot(name));
    }

    private void command(String action) {
        client.runOnClient(mc -> mc.getConnection().sendCommand("black " + action));
        client.waitTicks(8);
    }

    private static void log(String msg) { System.out.println("[pickup21] " + msg); }
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        log(message);
    }
}
