package dev.beijong.mcblack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class TransitCheck implements FabricClientGameTest {
    private final List<ScriptCrew> crew = new ArrayList<>();
    private ClientGameTestContext client;
    private TestServerContext server;
    private Sortie aircraft;
    private volatile String hud = "";
    private Map<BlockPos, BlockState> built;
    private static final BlockPos BARREL = new BlockPos(-1, 0, -3);
    private static final BlockPos PLANK = new BlockPos(-3, -1, -2);

    @Override public void runTest(ClientGameTestContext context) {
        client = context;
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> {
            if (overlay) hud = msg.getString();
        });
        ServerTickEvents.END_SERVER_TICK.register(this::observe);
        try (var world = client.worldBuilder().adjustSettings(w -> w.setAllowCommands(true)).create()) {
            server = world.getServer();
            world.getConnection().waitForChunksDownload();
            client.getInput().resizeWindow(1280, 720);
            client.runOnClient(mc -> mc.options.guiScale().set(2));
            try {
                server.runOnServer(s -> {
                    for (int i = 1; i <= 6; i++) crew.add(ScriptCrew.join(s, i));
                });
                client.waitFor(mc -> mc.level.players().size() == 7, 120);
                command("start");
                client.waitTicks(12);
                assemble();
                flyWithSix();
                flyWithSeven();
            } finally {
                server.runOnServer(s -> {
                    crew.forEach(bot -> bot.disconnect(s));
                    crew.clear();
                });
            }
        }
        log("PASS");
    }

    private void assemble() {
        var panel = new BlockPos(-2, 160, -2);
        var input = client.getInput();
        input.lookAt(panel);
        client.waitTicks(3);
        input.holdKey(o -> o.keyAttack);
        try {
            client.waitFor(mc -> mc.level.getBlockState(panel).isAir(), 80);
        } finally {
            input.releaseKey(o -> o.keyAttack);
        }
        input.pressKey(o -> o.keyHotbarSlots[2]);
        input.lookAt(panel.below());
        client.waitTicks(4);
        input.pressKey(o -> o.keyUse);
        client.waitTicks(6);
        server.runOnServer(s -> {
            var barrel = (Container) s.overworld().getBlockEntity(BARREL.above(160));
            barrel.setItem(4, new ItemStack(Items.COAL, 11));
        });
        capture("modified");
        command("assemble");
        server.runOnServer(s -> {
            aircraft = BlackEscape.current();
            built = Map.copyOf(aircraft.blocks);
            check(built.containsKey(PLANK) && built.get(PLANK).is(Blocks.OAK_PLANKS), "missing added plank");
            check(!built.containsKey(new BlockPos(-2, 0, -2)), "removed panel reappeared");
            check(aircraft.cargo.get(BARREL).countItem(Items.COAL) == 11, "cargo missing");
            log("assembled " + built.size() + " blocks with oak extension and 11 coal");
        });
    }

    private void flyWithSix() {
        // Shorten only the approach. Place six on a temporary pad 75 blocks before the actual gate.
        server.runOnServer(s -> {
            aircraft.flight.relocate(new Flight.Point(.5, 145, 625.5));
            for (var pad : BlockPos.betweenClosed(-8, 143, 617, 8, 143, 633))
                s.overworld().setBlock(pad, Blocks.SMOOTH_STONE.defaultBlockState(), 2);
            int i = 0;
            for (var player : s.getPlayerList().getPlayers()) {
                if (player != crew.getLast().player()) player.teleportTo(-2.5 + i++, 144, 625.5);
            }
        });
        client.waitTicks(14);
        command("pilot");
        server.runOnServer(s -> {
            for (int i = 0; i < 5; i++) crew.get(i).command(s, i == 0 ? "copilot" : "board");
            check(aircraft.flight.aboard() == 6, "expected six aboard");
        });
        var stranded = server.computeOnServer(s -> crew.getLast().player().position());
        var input = client.getInput();
        input.lookAt(0, 0);
        input.holdKeyFor(o -> o.keyJump, 64);
        client.waitTicks(8);
        log("approach " + hud);
        capture("approach");
        input.holdKeyFor(o -> o.keyUp, 136);
        client.waitTicks(8);
        log("six " + hud);
        capture("six");
        check(hud.contains("6/7") && hud.contains("还差1人") && hud.contains("地狱门"), hud);
        server.runOnServer(s -> {
            var p = aircraft.flight.position();
            var last = crew.getLast().player();
            log("blocked? " + p + ", stranded " + last.position());
            check(aircraft.level == s.overworld() && p.z() > 699 && p.z() < 700.5, "six not held at gate");
            check(last.level() == s.overworld() && last.position().distanceTo(stranded) < .1, "seventh moved");
            check(s.overworld().getBlockState(new BlockPos(18, 145, 700)).is(Blocks.OBSIDIAN), "no frame");
        });
    }

    private Map<UUID, Flight.Point> aboard;
    private Flight.Point exit, coast, lastApproach;
    private double entryYaw, exitYaw;

    private void flyWithSeven() {
        var input = client.getInput();
        input.holdKeyFor(o -> o.keyDown, 24);
        client.waitTicks(14);
        server.runOnServer(s -> {
            // Fixture for the rescue until the ladder is available.
            var last = crew.getLast().player();
            check(aircraft.flight.board(last.getUUID(), Flight.Role.CABIN), "seventh could not board");
            var feet = aircraft.flight.passenger(last.getUUID());
            last.teleportTo(feet.x(), feet.y(), feet.z());
            aboard = Map.copyOf(aircraft.flight.crew());
            log("ready " + aircraft.flight.position() + " " + aboard);
        });
        input.lookAt(3, 0);
        client.waitTicks(12);
        capture("seven");
        check(hud.contains("7/7"), hud);
        input.holdKey(o -> o.keyUp);
        try {
            client.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.NETHER, 220);
        } finally {
            input.releaseKey(o -> o.keyUp);
        }
        client.waitFor(mc -> mc.level != null && mc.level.players().size() == 7 && mc.player.isPassenger(), 180);
        client.waitTicks(25);
        capture("exit");
        log("exit " + hud);
        server.runOnServer(s -> {
            var nether = s.getLevel(Level.NETHER);
            check(aircraft == BlackEscape.current() && aircraft.level == nether, "replaced aircraft or wrong dimension");
            check(aircraft.blocks.equals(built), "changed airframe");
            check(aircraft.cargo.size() == 1 && aircraft.cargo.get(BARREL).countItem(Items.COAL) == 11, "changed cargo");
            check(aircraft.flight.crew().equals(aboard) && nether.players().size() == 7, "changed crew");
            for (var id : aboard.keySet()) {
                var player = aircraft.player(id);
                check(player != null && player.isAlive() && !player.isChangingDimension(), "missing player or ACK " + id);
                check(s.overworld().getPlayerByUUID(id) == null, "crew left behind " + id);
                var p = aircraft.flight.passenger(id);
                check(player.distanceToSqr(p.x(), p.y(), p.z()) < .5, "not on deck " + id);
            }
            int count = 0;
            for (var entity : s.overworld().getAllEntities())
                check(!(entity instanceof FlightPiece), "left behind a projection");
            for (var entity : nether.getAllEntities()) if (entity instanceof FlightPiece) count++;
            check(count == built.size() + 2, "duplicate or missing projection " + count);
            check(lastApproach.z() > 699 && lastApproach.z() < 700.5, "did not enter from approach");
            check(exit.equals(new Flight.Point(.5, 75, .5)) && coast.z() > 1, "lost forward speed");
            check(Math.abs(entryYaw - 3) < .2 && Math.abs(exitYaw - entryYaw) < .2, "lost heading");
            for (var pos : BlockPos.betweenClosed(-16, 59, -16, 16, 85, 64))
                check(nether.getBlockState(pos).isAir(), "blocked " + pos);
            log("same aircraft and " + count + " projections, 7 ACKs, 11 coal, clear through Z64");
        });
        check(hud.contains("7/7") && hud.contains("末地门"), hud);
        check(client.computeOnClient(mc -> {
            for (var entity : mc.level.entitiesForRendering()) {
                if (entity instanceof Display.BlockDisplay part && part.blockRenderState() != null
                        && part.blockRenderState().blockState().is(Blocks.OAK_PLANKS)
                        && part.position().distanceTo(mc.player.position()) < 6) return true;
            }
            return false;
        }), "client cannot see plank");
        input.holdKeyFor(o -> o.keyUp, 55);
        client.waitTicks(15);
        check(server.computeOnServer(s -> aircraft.flight.position().z() > 30), "failed to fly after crossing");
        capture("cruise");
    }

    private void observe(MinecraftServer s) {
        crew.forEach(ScriptCrew::tickConnection);
        if (aboard == null || crew.isEmpty()) return;
        var f = aircraft.flight;
        if (aircraft.level == s.overworld()) {
            lastApproach = f.position();
            entryYaw = f.yaw();
        } else if (exit == null) {
            exit = f.position();
            exitYaw = f.yaw();
            log("last approach " + lastApproach + " yaw=" + entryYaw + ", exit " + exit + " yaw=" + exitYaw);
        } else if (coast == null) {
            coast = f.position();
            log("next tick " + coast);
        }
    }

    private void command(String action) {
        client.runOnClient(mc -> mc.getConnection().sendCommand("black " + action));
        client.waitTicks(8);
    }

    private void capture(String name) {
        client.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(true));
        client.waitTicks(2);
        log(name + " " + client.takeScreenshot(name));
    }

    private static void log(String msg) { System.out.println("[gate10] " + msg); }
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
