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
            var pos = PLANK.above(160);
            s.overworld().setBlock(pos, Blocks.OAK_PLANKS.defaultBlockState(), 2);
            BlackEscape.placed(pilot, pos);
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
            player.teleportTo(.5, 60, 545.5);
        });
        client.waitTicks(8);
        input.pressKey(o -> o.keyHotbarSlots[4]);
        input.lookAt(0, 15);
        capture("sockets");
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

    private void observe(MinecraftServer s) {
        crew.forEach(ScriptCrew::tickConnection);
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
