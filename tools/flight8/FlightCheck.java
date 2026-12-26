package dev.beijong.mcblack.checks;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class FlightCheck implements FabricClientGameTest {
    private static final BlockPos START_DECK = new BlockPos(0, 160, 0);
    private static final BlockPos PANEL_OFFSET = new BlockPos(-2, 0, -2);
    private static final BlockPos PLANK_OFFSET = PANEL_OFFSET.below().west();

    private final List<ScriptCrew> crew = new ArrayList<>();
    private ClientGameTestContext client;
    private TestServerContext server;
    private volatile String hud = "";
    private volatile int bells;
    private record RotorSound(float pitch, float volume) {}
    private volatile RotorSound firstRotor, lastRotor;
    private int startTick;
    private volatile int liftTicks;

    @Override
    public void runTest(ClientGameTestContext context) {
        client = context;
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> {
            if (overlay && !hud.equals(msg.getString())) {
                hud = msg.getString();
                log("HUD " + hud);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(this::observeTick);
        try (var world = client.worldBuilder().adjustSettings(w -> w.setAllowCommands(true)).create()) {
            server = world.getServer();
            world.getConnection().waitForChunksDownload();
            client.getInput().resizeWindow(1280, 720);
            client.runOnClient(mc -> {
                mc.options.guiScale().set(2);
                mc.getSoundManager().addListener((sound, event, radius, relative) -> {
                    String name = sound.getIdentifier().getPath();
                    if (name.equals("block.bell.use")) {
                        bells++;
                        firstRotor = lastRotor = null;
                    } else if (name.equals("entity.phantom.flap")) {
                        lastRotor = new RotorSound(sound.getPitch(), sound.getVolume());
                        if (firstRotor == null) firstRotor = lastRotor;
                    } else return;
                    log("sound " + name + " pitch=" + sound.getPitch() + " volume=" + sound.getVolume());
                });
            });
            try {
                server.runOnServer(s -> {
                    for (int i = 1; i <= 6; i++) crew.add(ScriptCrew.join(s, i));
                });
                client.waitFor(mc -> mc.level.players().size() == 7, 60);
                checkHelipad();
                // A separate flat field four blocks below the helipad, with a gap between them.
                server.runCommand("fill -20 154 17 25 154 65 minecraft:grass_block");
                editAndAssemble();
                flyWithFive();
                watchFromPad();
                flyWithSeven();
                landAndUnpack();
            } finally {
                server.runOnServer(s -> {
                    crew.forEach(bot -> bot.disconnect(s));
                    crew.clear();
                });
            }
        }
        log("PASS");
    }

    // Measure the two flights initiated by the local player, in simulation ticks.
    private void observeTick(MinecraftServer s) {
        crew.forEach(ScriptCrew::tickConnection);
        if (crew.size() != 6) return;
        var localPlayer = s.getPlayerList().getPlayers().getFirst();
        var input = localPlayer.getLastClientInput();
        if (input.shift()) startTick = 0;
        if (startTick == 0 && input.jump() && localPlayer.getY() == START_DECK.getY()) {
            startTick = s.getTickCount();
            liftTicks = 0;
        }
        if (startTick != 0 && localPlayer.getY() > START_DECK.getY() + .1) {
            liftTicks = s.getTickCount() - startTick + 1;
            log("jump to first lift: " + liftTicks + " ticks");
            startTick = 0;
        }
    }

    private void checkHelipad() {
        command("start");
        client.waitTicks(12);
        var start = positions("start");
        check(start.stream().allMatch(p -> p.y == 159 && Math.hypot(p.x - .5, p.z - .5) <= 6),
                "seven players must start within boarding range");
        server.runOnServer(s -> {
            var level = s.overworld();
            check(level.getBlockState(START_DECK.below()).is(Blocks.LODESTONE), "missing controller");
            check(level.getBlockEntity(new BlockPos(10, 159, 8)) instanceof ChestBlockEntity chest
                    && !chest.isEmpty(), "missing optional supplies");
            for (var player : s.getPlayerList().getPlayers()) {
                var pack = player.getInventory();
                check(pack.contains(stack -> stack.is(Items.OAK_PLANKS))
                        && pack.contains(stack -> stack.is(Items.IRON_PICKAXE))
                        && pack.contains(stack -> stack.is(Items.STONE_AXE)), "incomplete starting kit");
            }
        });
        capture("helipad");
    }

    private void editAndAssemble() {
        // Aim from the first player's spawn point and use the supplied tools.
        var panel = START_DECK.offset(PANEL_OFFSET);
        var addition = START_DECK.offset(PLANK_OFFSET);
        var input = client.getInput();
        input.lookAt(panel);
        client.waitTicks(3);
        check(client.computeOnClient(mc -> !mc.level.getBlockState(panel).isAir()),
                "expected a solid cabin wall");
        input.holdKey(o -> o.keyAttack);
        try {
            client.waitFor(mc -> mc.level.getBlockState(panel).isAir(), 60);
        } finally {
            input.releaseKey(o -> o.keyAttack);
        }
        input.pressKey(o -> o.keyHotbarSlots[2]);
        input.lookAt(panel.below());
        client.waitTicks(4);
        input.pressKey(o -> o.keyUse);
        client.waitTicks(5);
        server.runOnServer(s -> {
            check(s.overworld().getBlockState(panel).isAir(), "wall still present");
            check(s.overworld().getBlockState(addition).is(Blocks.OAK_PLANKS), "plank was not placed");
        });
        capture("modified");
        command("assemble");
        client.waitTicks(8);
        check(client.computeOnClient(mc -> mc.level.getBlockState(addition).isAir()
                && mc.level.getBlockState(START_DECK.below()).isAir()), "assembly left blocks behind");
    }

    private void flyWithFive() {
        command("pilot");
        server.runOnServer(s -> {
            for (int i = 0; i < 4; i++) crew.get(i).command(s, i == 0 ? "copilot" : "board");
        });
        client.getInput().lookAt(0, 25);
        client.waitTicks(10);
        var waiting = positions("five-boarded").subList(5, 7);
        check(waiting.stream().allMatch(p -> p.y == 159), "two should still be on the pad");
        var input = client.getInput();
        takeOff(1);
        var lifted = positions("five-airborne");
        capture("five");
        check(lifted.subList(0, 5).stream().allMatch(p -> p.y > 163)
                && lifted.subList(5, 7).equals(waiting), "first flight must leave two behind");
        check(hud.contains("5/7") && hud.contains("还差2人"), "wrong headcount: " + hud);
        server.runOnServer(s -> crew.get(5).command(s, "board"));
        client.waitTicks(8);
        check(hud.contains("5/7") && positions("attempt-from-ground").subList(5, 7).equals(waiting),
                "an airborne cabin must not pull in a latecomer");
        input.holdKeyFor(o -> o.keyShift, 34);
        client.waitTicks(8);
        check(hud.contains("怠速"), "did not return to pad");
    }

    private void takeOff(int starts) {
        var input = client.getInput();
        input.holdKey(o -> o.keyJump);
        try {
            client.waitTicks(53);
            check(bells == starts, "missing or repeated launch bell");
            var first = firstRotor;
            var latest = lastRotor;
            check(positions("before-lift").getFirst().y <= START_DECK.getY() + .1, "lifted too soon");
            log("pre-lift rotor " + first + " to " + latest);
            check(first != null && latest != null && first.volume > 0 && latest.volume > first.volume
                    && latest.pitch > first.pitch + .4f, "rotor did not accelerate and grow louder before lift");
            client.waitTicks(26);
        } finally {
            input.releaseKey(o -> o.keyJump);
        }
        client.waitTicks(8);
        check(Math.abs(liftTicks - 60) <= 1, "wrong takeoff delay: " + liftTicks);
    }

    // Exchange places with one of the two waiting players and watch the next flight from outside.
    private void watchFromPad() {
        var input = client.getInput();
        command("leave");
        input.pressKey(o -> o.keyHotbarSlots[8]);
        input.lookAt(-90, -10);
        input.holdKeyFor(o -> o.keyDown, 29);
        client.waitTicks(10);
        server.runOnServer(s -> {
            crew.getFirst().command(s, "pilot");
            crew.get(4).command(s, "board");
        });
        capture("from-pad");
        holdVertical(true, 75);
        input.lookAt(-90, -24);
        client.waitTicks(10);
        var above = positions("ground-view");
        check(above.getFirst().y == 159 && above.getLast().y == 159
                && above.subList(1, 6).stream().allMatch(p -> p.y > 163), "wrong group left on pad");
        check(client.computeOnClient(mc -> mc.level.players().stream().filter(p -> p.getY() > 163).count() == 5),
                "ground client lost sight of airborne players");
        check(bells == 2, "ground client missed the launch signal");
        capture("from-below");
        holdVertical(false, 35);
        client.waitTicks(10);
        server.runOnServer(s -> crew.getFirst().command(s, "copilot"));
        input.lookAt(-90, -10);
        input.holdKeyFor(o -> o.keyUp, 24);
        command("pilot");
        input.lookAt(0, 25);
    }

    private void holdVertical(boolean up, int ticks) {
        server.runOnServer(s -> crew.getFirst().verticalInput(up, !up));
        client.waitTicks(ticks);
        server.runOnServer(s -> crew.getFirst().verticalInput(false, false));
    }

    private void flyWithSeven() {
        server.runOnServer(s -> crew.getLast().command(s, "board"));
        client.waitTicks(12);
        var seats = positions("boarded");
        check(seats.stream().distinct().count() == 7, "overlapping crew");
        check(seats.stream().allMatch(p -> Math.abs(p.y - 160) < .1), "not all seven reached the deck");
        capture("boarded");
        check(hud.contains("7/7") && hud.contains("油 40%") && hud.contains("↑"),
                "incomplete cockpit readout: " + hud);
        var input = client.getInput();
        input.holdKeyFor(o -> o.keyJump, 15);
        capture("spooling");
        check(hud.contains("起飞") && bells == 3, "missing preflight signal");
        input.holdKeyFor(o -> o.keyShift, 5);
        client.waitTicks(48);
        check(hud.contains("怠速") && positions("aborted").stream().allMatch(p -> Math.abs(p.y - 160) < .1),
                "abort should keep seven on the ground");

        takeOff(4);
        var airborne = positions("seven-airborne");
        capture("seven");
        double height = airborne.getFirst().y;
        check(height > 163 && airborne.stream().allMatch(p -> Math.abs(p.y - height) < .1),
                "not all seven left together");
        check(hud.contains("飞行") && hud.contains("7/7"), "incorrect airborne readout");
        check(client.computeOnClient(mc -> mc.level.players().size() == 7
                && mc.level.players().stream().allMatch(p -> Math.abs(p.getY() - height) < .25)),
                "pilot client lost crew");
        client.waitTicks(14);
        check(airborne.equals(positions("hover")), "hover drift");
        input.lookAt(90, 20);
        client.waitTicks(38);
        check(hud.contains("←"), "heading indicator did not turn");
        capture("heading");
        input.lookAt(0, 25);
        client.waitTicks(38);
        check(hud.contains("↑"), "heading did not recover");
    }

    private void landAndUnpack() {
        var input = client.getInput();
        input.holdKeyFor(o -> o.keyUp, 52);
        client.waitTicks(15);
        var cruise = positions("cruise");
        check(cruise.stream().allMatch(p -> p.z > 27), "crew did not follow forward flight");
        input.holdKeyFor(o -> o.keyLeft, 15);
        client.waitTicks(12);
        var strafe = positions("strafe");
        check(strafe.getFirst().x > cruise.getFirst().x + 4, "no lateral movement");
        check(client.computeOnClient(mc -> {
            for (var entity : mc.level.entitiesForRendering()) {
                if (entity instanceof Display.BlockDisplay part && part.blockRenderState() != null
                        && part.blockRenderState().blockState().is(Blocks.OAK_PLANKS)
                        && part.position().distanceTo(strafe.getFirst()) < 4) return true;
            }
            return false;
        }), "client cannot see the added plank travelling with the aircraft");
        capture("approach");
        command("board");
        server.runOnServer(s -> crew.getFirst().command(s, "pilot"));
        input.lookAt(172, 4);
        client.waitTicks(12);
        capture("handoff");
        holdVertical(false, 52);
        client.waitTicks(8);
        var landed = positions("new-pilot-landing");
        check(hud.contains("怠速") && landed.stream().allMatch(p -> Math.abs(p.y - 156) < .1),
                "relief pilot did not land on grass");
        server.runOnServer(s -> crew.forEach(bot -> bot.command(s, "leave")));
        command("leave");
        command("disassemble");
        check(positions("disembarked").stream().allMatch(p -> p.distanceTo(landed.get(1)) < 8),
                "a player did not disembark near the new landing site");
        var deck = BlockPos.containing(landed.get(1)).offset(-1, 0, -2);
        log("restored at " + deck);
        server.runOnServer(s -> {
            var level = s.overworld();
            check(level.getBlockState(deck.below()).is(Blocks.LODESTONE), "missing controller after flight");
            check(level.getBlockState(deck.offset(PLANK_OFFSET)).is(Blocks.OAK_PLANKS), "lost added plank");
            check(level.getBlockState(deck.offset(PANEL_OFFSET)).isAir(), "removed panel reappeared");
            check(level.getBlockState(START_DECK.below(2)).is(Blocks.CONCRETE.gray()),
                    "took the helipad with us");
        });
        capture("exit");
        input.lookAt(-90, 0);
        input.holdKeyFor(o -> o.keyDown, 45);
        input.lookAt(deck.above());
        client.waitTicks(12);
        capture("restored");
    }

    private List<Vec3> positions(String step) {
        var all = server.computeOnServer(s -> s.getPlayerList().getPlayers().stream().map(Entity::position).toList());
        log(step + " " + all);
        check(all.size() == 7, "player count changed");
        return all;
    }

    private void command(String action) {
        client.runOnClient(mc -> mc.getConnection().sendCommand("black " + action));
        client.waitTicks(4);
    }

    private void capture(String name) {
        client.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(true));
        client.waitTicks(2);
        log("frame " + client.takeScreenshot(name));
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static void log(String message) {
        System.out.println("[flight8] " + message);
    }
}
