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
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class EndCheck implements FabricClientGameTest {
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
            client.getInput().resizeWindow(960, 540);
            client.runOnClient(mc -> mc.options.guiScale().set(2));
            try {
                server.runOnServer(s -> {
                    for (int i = 1; i <= 6; i++) crew.add(ScriptCrew.join(s, i));
                });
                client.waitFor(mc -> mc.level.players().size() == 7, 120);
                command("start");
                client.waitTicks(12);
                approach();
                sites();
                install();
                crossing();
                stage();
            } finally {
                server.runOnServer(s -> {
                    crew.forEach(bot -> bot.disconnect(s));
                    crew.clear();
                });
            }
        }
        log("PASS");
    }


    private void approach() {
        server.runOnServer(s -> {
            aircraft = BlackEscape.current();
            aircraft.player(id).setGameMode(GameType.SURVIVAL);
            var pilot = crew.getFirst().player();
            for (int x = -3; x >= -5; x--) {
                var pos = new BlockPos(x, 159, -1);
                s.overworld().setBlock(pos, Blocks.OAK_PLANKS.defaultBlockState(), 2);
                BlackEscape.placed(pilot, pos);
            }
            var barrel = (Container) s.overworld().getBlockEntity(BARREL.above(160));
            barrel.setItem(4, new ItemStack(Items.COAL, 11));
        });
        command("assemble");
        command("board");
        server.runOnServer(s -> {
            built = Map.copyOf(aircraft.blocks);
            check(built.containsKey(PLANK), "added platform");
            for (int i = 0; i < crew.size(); i++) crew.get(i).command(s, i == 0 ? "pilot" : i == 1 ? "copilot" : "board");
            check(aircraft.flight.aboard() == 7, "7 on deck");
            crew.getFirst().player().setYRot(0);
            crew.getFirst().verticalInput(true, false);
        });
        client.waitTicks(68);
        server.runOnServer(s -> {
            crew.getFirst().verticalInput(false, false);
            check(aircraft.flight.airborne(), "pilot takeoff");
            var before = aircraft.flight.position();
            aircraft.flight.relocate(new Flight.Point(.5, 75, 392.5));
            check(aircraft.transfer(s.getLevel(Level.NETHER), before), "fixture transfer");
        });
        client.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.NETHER && mc.level.players().size() == 7, 1200);
        client.waitTicks(15);
        log("approach " + hud);
    }

    private void sites() {
        server.runOnServer(s -> {
            var nether = aircraft.level;
            check(nether == s.getLevel(Level.NETHER), "in nether");
            for (var pos : List.of(new BlockPos(-11,59,145), new BlockPos(-3,60,303), new BlockPos(-11,59,465))) {
                check(nether.getBlockEntity(pos) instanceof Container chest && chest.countItem(Items.ENDER_PEARL) == 2,
                        "missing 2 pearls at " + pos);
            }
            check(nether.getBlockState(new BlockPos(0,59,544)).is(Blocks.POLISHED_BLACKSTONE_BRICKS), "rope landing");
            check(nether.getBlockState(new BlockPos(10,49,550)).is(Blocks.LAVA), "lava sea");
            for (int x : new int[]{-3, 0, 3}) check(nether.getBlockState(new BlockPos(x,60,547)).is(Blocks.CONCRETE.black()), "empty socket " + x);
            log("three chests, six pearls, lava and three empty sockets");
        });
        check(hud.contains("末地门") && hud.contains("宽台") && hud.contains("0/3"), hud);
    }

    private static final Flight.Point PICKUP = new Flight.Point(3.5, 74, 544.5);

    private void install() {
        server.runOnServer(s -> {
            var f = aircraft.flight;
            f.holdAt(PICKUP);
            var placer = aircraft.player(id);
            placer.getInventory().setItem(4, new ItemStack(Items.ENDER_PEARL, 4));
            // The client has the first cabin spot. Shorten the walk to the doorway.
            for (int i = 0; i < 15; i++) f.walk(id, 0, -1, 0, false,
                    (x, y, z) -> aircraft.blocks.containsKey(new BlockPos(x, y, z)));
            crew.getFirst().command(s, "ladder");
        });
        client.waitTicks(20);
        var input = client.getInput();
        input.lookAt(0, 15);
        input.holdKey(o -> o.keyShift);
        input.holdKeyFor(o -> o.keyJump, 5);
        client.waitTicks(73);
        input.releaseKey(o -> o.keyShift);
        client.waitTicks(6);
        server.runOnServer(s -> {
            var player = aircraft.player(id);
            log("ladder landed " + player.position() + " " + aircraft.status());
            check(aircraft.flight.aboard() == 6 && !aircraft.climbing(id) && Math.abs(player.getY() - 60) < .2, "ladder descent");
            player.teleportTo(.5, 60, 543.5);
        });
        client.waitTicks(8);
        input.pressKey(o -> o.keyHotbarSlots[4]);
        input.lookAt(0, 15);
        capture("sockets");
        server.runOnServer(s -> aircraft.player(id).teleportTo(.5, 60, 545.5));
        client.waitTicks(6);
        click(3, 1);
        click(3, 1);
        click(-3, 2);
        click(0, 3);
        input.lookAt(0, -35);
        client.waitTicks(62);
        capture("opened");
    }

    private void click(int x, int filled) {
        var pos = new BlockPos(x, 60, 547);
        var input = client.getInput();
        input.lookAt(pos);
        client.waitTicks(5);
        input.pressKey(o -> o.keyUse);
        client.waitTicks(7);
        server.runOnServer(s -> {
            var state = aircraft.level.getBlockState(pos);
            var pearls = aircraft.player(id).getMainHandItem().getCount();
            log("clicked " + x + " state=" + state + " hand=" + pearls + " " + aircraft.status());
            check(state.is(Blocks.SEA_LANTERN) && pearls == 4 - filled, "clicked pearl " + x);
            check(aircraft.status().contains(filled + "/3") && aircraft.level.dimension() == Level.NETHER, "manual opening");
        });
    }

    private Map<UUID, Flight.Point> aboard;
    private Flight.Point lastApproach, exit, coast;
    private double entryYaw, exitYaw;

    private void pilot(boolean forward) {
        var input = new Input(forward, false, false, false, false, false, false);
        crew.getFirst().player().connection.handlePlayerInput(new ServerboundPlayerInputPacket(input));
    }

    private void blocked(boolean hanging) {
        server.runOnServer(s -> pilot(true));
        client.waitTicks(25);
        server.runOnServer(s -> {
            pilot(false);
            var f = aircraft.flight;
            log("held hanging=" + hanging + " " + f.position() + " " + aircraft.status());
            check(aircraft.level.dimension() == Level.NETHER && f.position().z() >= 549.8 && f.position().z() < 550.5,
                    "six held at gate");
            check(aircraft.status().contains("还差1人") && f.aboard() == 6 && aircraft.climbing(id) == hanging,
                    "missing one");
            f.holdAt(PICKUP);
            // A discontinuous reset excites the old swing. Lower a fresh line after returning.
            if (!hanging) {
                crew.getFirst().command(s, "haul");
                crew.getFirst().command(s, "ladder");
            }
        });
        client.waitTicks(10);
    }

    private void crossing() {
        blocked(false);
        server.runOnServer(s -> {
            var foot = aircraft.ladder.foot();
            log("ladder foot " + foot);
            aircraft.player(id).teleportTo(foot.x(), 60, foot.z());
        });
        client.waitTicks(5);
        var input = client.getInput();
        input.lookAt(-90, -50);
        input.holdKeyFor(o -> o.keyJump, 16);
        client.waitTicks(5);
        check(server.computeOnServer(s -> aircraft.climbing(id)), "grabbed rope from frame");
        capture("hanging");
        blocked(true);
        input.holdKeyFor(o -> o.keyJump, 73);
        client.waitTicks(8);
        server.runOnServer(s -> {
            check(aircraft.flight.aboard() == 7 && !aircraft.climbing(id), "back on deck");
            aboard = Map.copyOf(aircraft.flight.crew());
            crew.getFirst().player().setYRot(3);
            pilot(true);
        });
        client.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.END, 480);
        server.runOnServer(s -> pilot(false));
        client.waitFor(mc -> mc.level != null && mc.level.players().size() == 7, 300);
        client.waitTicks(20);
        input.lookAt(0, 10);
        capture("exit");
        server.runOnServer(s -> {
            var level = aircraft.level;
            log("in End " + aircraft.status());
            check(level.dimension() == Level.END && BlackEscape.current() == aircraft, "aircraft identity");
            check(aircraft.flight.crew().equals(aboard) && aircraft.blocks.equals(built), "unchanged local crew and platform");
            check(aircraft.cargo.get(BARREL).countItem(Items.COAL) == 11 && aircraft.ladder.deployed(), "cargo and ladder");
            for (var uuid : aboard.keySet()) {
                var player = aircraft.player(uuid);
                check(player != null && player.isAlive() && !player.isChangingDimension(), "ACK " + uuid);
                check(s.getLevel(Level.NETHER).getPlayerByUUID(uuid) == null, "abandoned crew member");
            }
            check(lastApproach.z() > 549 && lastApproach.z() < 550.5, "entered from approach");
            check(exit.equals(new Flight.Point(.5, 100, -111.5)) && coast.z() > -111, "lost forward speed");
            check(Math.abs(entryYaw - 3) < .2 && Math.abs(exitYaw - entryYaw) < .2, "lost heading");
        });
    }

    private void stage() {
        server.runOnServer(s -> {
            var end = aircraft.level;
            for (var pos : BlockPos.betweenClosed(-16, 86, -128, 16, 114, -65)) {
                if (!end.getBlockState(pos).isAir()) throw new AssertionError("exit obstruction " + pos);
            }
            check(end.getBlockEntity(new BlockPos(-11, 79, -90)) instanceof Container stock
                    && stock.countItem(Items.BOW) >= 7 && stock.countItem(Items.COAL) >= 8, "gear for all seven");
            check(end.getDragonFight() != null && !end.getDragonFight().hasPreviouslyKilledDragon(), "vanilla dragon fight");
            log("clear corridor, seven kits and vanilla fight " + aircraft.status());
        });
        check(hud.contains("整备台") && hud.contains("7/7"), hud);
        for (int i = 0; i < 40 && server.computeOnServer(s -> aircraft.level.getDragons().isEmpty()); i++)
            client.waitTicks(10);
        server.runOnServer(s -> {
            var f = aircraft.flight;
            Flight.Deck deck = (x, y, z) -> aircraft.blocks.containsKey(new BlockPos(x, y, z));
            for (int i = 0; i < 5; i++) f.walk(id, -1, 0, f.yaw(), false, deck);
            for (int i = 0; i < 15; i++) f.walk(id, 0, -1, f.yaw(), false, deck);
            check(f.crew().get(id).x() < -4.5, "stand on the added platform after transit");
        });
        client.getInput().lookAt(0, 5);
        client.waitTicks(15);
        capture("island");
        server.runOnServer(s -> {
            var level = aircraft.level;
            check(level.getDragons().size() == 1, "live vanilla dragon on new world");
            int crystals = 0, caged = 0;
            for (var entity : level.getAllEntities()) {
                if (!(entity instanceof net.minecraft.world.entity.boss.enderdragon.EndCrystal)) continue;
                crystals++;
                var center = entity.blockPosition();
                for (var cell : BlockPos.betweenClosed(center.offset(-2, 0, -2), center.offset(2, 3, 2))) {
                    if (level.getBlockState(cell).is(Blocks.IRON_BARS)) { caged++; break; }
                }
            }
            log("vanilla dragon and " + crystals + " crystals including " + caged + " cages");
            check(crystals > caged && caged > 0, "open and caged crystals");
            // Isolate the vanilla victory event from the actual battle.
            level.getDragons().getFirst().kill(level);
        });
        client.waitTicks(12);
        capture("return");
        log("victory " + hud);
        check(hud.contains("中央返回门"), hud);
    }

    private void observe(MinecraftServer s) {
        crew.forEach(ScriptCrew::tickConnection);
        if (aboard == null || crew.isEmpty()) return;
        var f = aircraft.flight;
        if (aircraft.level.dimension() == Level.NETHER) {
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

    private static void log(String msg) { System.out.println("[end16] " + msg); }
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
