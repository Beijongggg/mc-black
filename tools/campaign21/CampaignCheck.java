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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class CampaignCheck implements FabricClientGameTest {
    private final List<ScriptCrew> crew = new ArrayList<>();
    private ClientGameTestContext client;
    private TestServerContext server;
    private Sortie aircraft;
    private UUID id;
    private volatile String hud = "";
    private Map<BlockPos, BlockState> built;
    private static final BlockPos BARREL = new BlockPos(-1, 0, -3);
    private static final BlockPos PLANK = new BlockPos(-5, -1, -1);

    @Override public void runTest(ClientGameTestContext context) {
        client = context;
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> {
            if (overlay) hud = msg.getString();
        });
        ServerTickEvents.END_SERVER_TICK.register(this::observe);
        try (var world = client.worldBuilder().adjustSettings(w -> w.setAllowCommands(true)).create()) {
            server = world.getServer();
            world.getConnection().waitForChunksDownload();
            id = client.computeOnClient(mc -> mc.player.getUUID());
            client.getInput().resizeWindow(1152, 648);
            client.runOnClient(mc -> mc.options.guiScale().set(2));
            try {
                server.runOnServer(s -> {
                    for (int i = 1; i <= 6; i++) crew.add(ScriptCrew.join(s, i));
                });
                client.waitFor(mc -> mc.level.players().size() == 7, 120);
                command("start");
                client.waitTicks(12);
                assemble();
                takeoff();
                nether();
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
        server.runOnServer(s -> {
            aircraft = BlackEscape.current();
            aircraft.player(id).setGameMode(GameType.SURVIVAL);
        });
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
            // Extend the player's new plank with the three walkable blocks from the #16 fixture.
            for (int x = -3; x >= -5; x--) {
                var pos = new BlockPos(x, 159, -1);
                s.overworld().setBlock(pos, Blocks.OAK_PLANKS.defaultBlockState(), 2);
                BlackEscape.placed(aircraft.player(id), pos);
            }
            var barrel = (Container) s.overworld().getBlockEntity(BARREL.above(160));
            barrel.setItem(4, new ItemStack(Items.COAL, 11));
        });
        capture("modified");
        command("assemble");
        server.runOnServer(s -> {
            built = Map.copyOf(aircraft.blocks);
            check(built.containsKey(new BlockPos(-3, -1, -2)), "missing player addition");
            check(built.containsKey(PLANK) && built.get(PLANK).is(Blocks.OAK_PLANKS), "missing added plank");
            check(!built.containsKey(new BlockPos(-2, 0, -2)), "removed panel reappeared");
            check(aircraft.cargo.get(BARREL).countItem(Items.COAL) == 11, "cargo missing");
            log("assembled " + built.size() + " blocks with oak extension and 11 coal");
        });
    }

    private void takeoff() {
        command("board");
        server.runOnServer(s -> {
            for (int i = 0; i < crew.size(); i++) crew.get(i).command(s, i == 0 ? "pilot" : i == 1 ? "copilot" : "board");
            check(aircraft.flight.aboard() == 7, "7 on deck");
            crew.getFirst().player().setYRot(0);
            crew.getFirst().verticalInput(true, false);
        });
        client.waitTicks(68);
        server.runOnServer(s -> {
            crew.getFirst().verticalInput(false, false);
            check(aircraft.flight.airborne(), "pilot takeoff");
            log("lift " + aircraft.flight.position() + " " + aircraft.status());
        });
    }

    private void nether() {
        server.runOnServer(s -> {
            var f = aircraft.flight;
            f.holdAt(new Flight.Point(.5, 145, 661.5));
            Flight.Deck deck = (x, y, z) -> aircraft.blocks.containsKey(new BlockPos(x, y, z));
            for (int i = 0; i < 5; i++) f.walk(id, -1, 0, 0, false, deck);
            for (int i = 0; i < 30; i++) f.walk(id, 0, -1, 0, false, deck);
            check(f.crew().get(id).x() < -4.5, "stand on the added platform");
            crew.getFirst().command(s, "ladder");
        });
        client.getInput().lookAt(-7, 5);
        client.waitTicks(20);
        capture("rift");
        client.waitTicks(45);
        capture("parting");
        cross(false);
    }

    private Map<UUID, Flight.Point> aboard;
    private Flight.Point lastApproach, exit, coast;
    private double entryYaw, exitYaw;

    private void pilot(boolean forward) {
        var input = new Input(forward, false, false, false, false, false, false);
        crew.getFirst().player().connection.handlePlayerInput(new ServerboundPlayerInputPacket(input));
    }

    private ServerLevel source;

    private void cross(boolean end) {
        server.runOnServer(s -> {
            check(aircraft.flight.aboard() == 7 && aircraft.ladder.deployed(), "seven and ladder before crossing");
            aboard = Map.copyOf(aircraft.flight.crew());
            source = aircraft.level;
            lastApproach = exit = coast = null;
            crew.getFirst().player().setYRot(3);
            pilot(true);
        });
        var destination = end ? Level.END : Level.NETHER;
        client.waitFor(mc -> mc.level != null && mc.level.dimension() == destination, 600);
        client.waitFor(mc -> mc.level != null && mc.level.players().size() == 7, 300);
        client.waitTicks(25);
        capture(end ? "end" : "nether");
        log("exit client " + hud);
        server.runOnServer(s -> {
            var f = aircraft.flight;
            var level = aircraft.level;
            check(level == s.getLevel(destination) && BlackEscape.current() == aircraft, "original aircraft");
            check(f.crew().equals(aboard) && aircraft.blocks.equals(built), "unchanged local crew and platform");
            check(aircraft.cargo.get(BARREL).countItem(Items.COAL) == 11, "barrel contents");
            check(aircraft.ladder.deployed() && aircraft.ladder.length() > 15, "lost ladder");
            for (var uuid : aboard.keySet()) {
                var player = aircraft.player(uuid);
                check(player != null && player.isAlive() && !player.isChangingDimension(), "ACK " + uuid);
                check(source.getPlayerByUUID(uuid) == null, "abandoned crew member");
                var p = f.passenger(uuid);
                check(player.distanceToSqr(p.x(), p.y(), p.z()) < .5, "not on deck " + uuid);
            }
            int count = 0;
            for (var entity : source.getAllEntities())
                check(!(entity instanceof FlightPiece), "left behind a projection");
            for (var entity : level.getAllEntities()) if (entity instanceof FlightPiece) count++;
            check(count == built.size() + 2 + 36, "body + seats + extended ladder " + count);
            var target = end ? new Flight.Point(.5, 100, -111.5) : new Flight.Point(.5, 75, .5);
            check(Math.abs(lastApproach.z() - (end ? 550.5 : 700.5)) < .7, "entered from approach");
            check(exit.equals(target) && coast.z() > target.z() + .5, "lost forward speed");
            check(Math.abs(entryYaw - 3) < .2 && Math.abs(exitYaw - entryYaw) < .2, "lost heading");
            var from = end ? new BlockPos(-16, 86, -128) : new BlockPos(-16, 59, -16);
            var through = end ? new BlockPos(16, 114, -65) : new BlockPos(16, 85, 64);
            for (var pos : BlockPos.betweenClosed(from, through)) {
                if (!level.getBlockState(pos).isAir()) throw new AssertionError("exit obstruction " + pos);
            }
            log("same aircraft, " + count + " projections, 7 ACKs, 11 coal, ladder foot " + aircraft.ladder.foot()
                    + ", clear " + from + " to " + through + ", " + aircraft.status());
            source = null;
        });
        check(hud.contains("7/7") && hud.contains(end ? "整备台" : "末地门"), hud);
        check(client.computeOnClient(mc -> {
            boolean plank = false, rung = false;
            for (var entity : mc.level.entitiesForRendering()) {
                if (entity instanceof Display.BlockDisplay part && part.blockRenderState() != null
                        && part.position().distanceTo(mc.player.position()) < 6) {
                    var block = part.blockRenderState().blockState();
                    plank |= block.is(Blocks.OAK_PLANKS);
                    rung |= block.is(Blocks.BIRCH_PLANKS);
                }
            }
            return plank && rung;
        }), "client cannot see plank and ladder");
    }

    private void observe(MinecraftServer s) {
        crew.forEach(ScriptCrew::tickConnection);
        if (source == null || crew.isEmpty()) return;
        var f = aircraft.flight;
        if (aircraft.level == source) {
            lastApproach = f.position();
            entryYaw = f.yaw();
        } else if (exit == null) {
            exit = f.position();
            exitYaw = f.yaw();
            pilot(false); // Release on the crossing tick. The next tick can only coast.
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

    private static void log(String msg) { System.out.println("[campaign21] " + msg); }
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
