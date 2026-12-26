package dev.beijong.mcblack.checks;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class FlightCheck implements FabricClientGameTest {
    private final List<ScriptCrew> crew = new ArrayList<>();
    private ClientGameTestContext client;
    private TestServerContext server;
    private volatile String hud = "";

    @Override
    public void runTest(ClientGameTestContext context) {
        client = context;
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> {
            if (overlay && !hud.equals(msg.getString())) {
                hud = msg.getString();
                log("HUD " + hud);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> crew.forEach(ScriptCrew::acknowledge));
        try (var world = client.worldBuilder().adjustSettings(w -> w.setAllowCommands(true)).create()) {
            server = world.getServer();
            world.getConnection().waitForChunksDownload();
            client.getInput().resizeWindow(1280, 720);
            client.runOnClient(mc -> {
                mc.options.guiScale().set(2);
                mc.getSoundManager().addListener((sound, event, radius, relative) -> {
                    String name = sound.getIdentifier().getPath();
                    if (name.equals("block.bell.use") || name.equals("entity.phantom.flap"))
                        log("sound " + name + " pitch=" + sound.getPitch() + " volume=" + sound.getVolume());
                });
            });
            try {
                server.runOnServer(s -> {
                    for (int i = 1; i <= 6; i++) crew.add(ScriptCrew.join(s, i));
                });
                client.waitFor(mc -> mc.level.players().size() == 7, 60);
                checkHelipad();
                editAndAssemble();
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

    private void checkHelipad() {
        command("start");
        client.waitTicks(12);
        var start = positions("start");
        check(start.stream().allMatch(p -> p.y == 159 && Math.hypot(p.x - .5, p.z - .5) <= 6),
                "seven players must start within boarding range");
        server.runOnServer(s -> {
            var level = s.overworld();
            check(level.getBlockState(new BlockPos(0, 159, 0)).is(Blocks.LODESTONE), "missing controller");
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
        var panel = new BlockPos(-2, 160, -2);
        var addition = panel.below().west();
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
                && mc.level.getBlockState(new BlockPos(0, 159, 0)).isAir()), "assembly left blocks behind");
        command("pilot");
        server.runOnServer(s -> {
            for (int i = 0; i < crew.size(); i++) crew.get(i).command(s, i == 0 ? "copilot" : "board");
        });
        client.waitTicks(12);
        var seats = positions("boarded");
        check(seats.stream().distinct().count() == 7, "overlapping crew");
        check(seats.stream().allMatch(p -> Math.abs(p.y - 160) < .1), "not all seven reached the deck");
        capture("boarded");
        check(hud.contains("7/7") && hud.contains("油") && hud.contains("%") && hud.contains("↑"),
                "incomplete cockpit readout: " + hud);
    }

    private void flyWithSeven() {
        var input = client.getInput();
        input.holdKeyFor(o -> o.keyJump, 15);
        capture("spooling");
        check(hud.contains("起飞"), "pilot did not start the rotor");
        input.holdKeyFor(o -> o.keyShift, 5);
        client.waitTicks(48);
        check(hud.contains("怠速") && positions("aborted").stream().allMatch(p -> Math.abs(p.y - 160) < .1),
                "abort should keep seven on the ground");

        input.holdKey(o -> o.keyJump);
        client.waitTicks(53);
        check(positions("before-lift").getFirst().y <= 160.1, "lifted too soon");
        client.waitTicks(26);
        input.releaseKey(o -> o.keyJump);
        client.waitTicks(8);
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
        input.holdKeyFor(o -> o.keyShift, 34);
        client.waitTicks(8);
        check(hud.contains("怠速"), "not landed");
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
