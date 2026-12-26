package dev.beijong.mcblack.checks;

import dev.beijong.mcblack.BlackEscape;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class DeckCheck implements FabricClientGameTest {
    private ClientGameTestContext client;
    private TestServerContext server;
    private ScriptCrew pilot, loader;

    @Override public void runTest(ClientGameTestContext context) {
        client = context;
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (pilot != null) pilot.tickConnection();
            if (loader != null) loader.tickConnection();
        });
        try (var world = client.worldBuilder().adjustSettings(w -> w.setAllowCommands(true)).create()) {
            server = world.getServer();
            world.getConnection().waitForChunksDownload();
            server.runOnServer(s -> {
                pilot = ScriptCrew.join(s, 1);
                loader = ScriptCrew.join(s, 2);
            });
            try {
                command("start");
                BlockPos barrel = new BlockPos(-1, 160, -3);
                server.runOnServer(s -> {
                    var level = s.overworld();
                    check(level.getBlockState(barrel).is(Blocks.BARREL), "missing cargo barrel");
                    ((Container) level.getBlockEntity(barrel)).setItem(4, new ItemStack(Items.COAL, 11));
                });
                command("assemble");
                command("disassemble");
                server.runOnServer(s -> {
                    var contents = (Container) s.overworld().getBlockEntity(barrel);
                    check(contents != null && contents.getItem(4).getCount() == 11, "cargo lost during assembly");
                });
                command("assemble");
                check(client.computeOnClient(mc -> mc.level.getBlockState(barrel).isAir()), "barrel left on ground");
                command("board");
                server.runOnServer(s -> {
                    loader.command(s, "board");
                    pilot.command(s, "pilot");
                    pilot.player().setYRot(0);
                    pilot.player().setLastClientInput(new Input(false,false,false,false,true,false,false));
                });
                client.waitTicks(78);
                server.runOnServer(s -> pilot.player().setLastClientInput(Input.EMPTY));
                client.waitTicks(7);
                var start = position("hover");
                check(start.y > 162, "did not lift off");
                check(client.computeOnClient(mc -> !mc.player.isPassenger()), "crew still riding");
                server.runOnServer(s -> {
                    var person = loader.player();
                    person.setYRot(180);
                    person.setXRot(20);
                    loader.command(s, "use");
                    check(person.containerMenu instanceof ChestMenu, "second player cannot open shared cargo");
                    check(person.containerMenu.quickMoveStack(person, 57).is(Items.BREAD), "bread deposit failed");
                    person.closeContainer();
                });
                look(-.5, start.y + .5, -2.5);
                clickUse();
                check(client.computeOnClient(mc -> mc.player.containerMenu instanceof ChestMenu
                        && mc.player.containerMenu.getSlot(4).getItem().getCount() == 11), "cannot open flying barrel");
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    check(player.containerMenu.quickMoveStack(player, 0).is(Items.BREAD), "bread pickup failed");
                    check(player.getInventory().getItem(3).getCount() == 10, "bread was not shared exactly once");
                });
                client.runOnClient(mc -> mc.player.closeContainer());
                client.waitTicks(5);
                look(1.5, start.y + .5, -2.5);
                clickUse();
                check(client.computeOnClient(mc -> mc.player.containerMenu instanceof CraftingMenu), "no crafting grid");
                client.runOnClient(mc -> mc.player.closeContainer());
                client.waitTicks(5);
                client.runOnClient(mc -> mc.player.setYRot(0));
                client.getInput().holdKeyFor(o -> o.keyLeft, 5);
                client.waitTicks(5);
                var edge = position("walk");
                check(edge.x > start.x + .45 && edge.x < 3.0, "WASD did not walk to door");
                check(Math.abs(start.y - edge.y) < .15, "lost deck height");
                extendAndCut(start.y);
            } finally {
                server.runOnServer(s -> {
                    pilot.disconnect(s);
                    pilot = null;
                    loader.disconnect(s);
                    loader = null;
                });
            }
        }
        System.out.println("[deck9] PASS");
    }

    private void extendAndCut(double height) {
        var input = client.getInput();
        input.pressKey(o -> o.keyHotbarSlots[2]);
        input.holdKey(o -> o.keyShift);
        input.holdKeyFor(o -> o.keyLeft, 18);
        client.waitTicks(5);
        check(position("crouch").x > 3, "could not lean over edge");
        look(3, height - .4, .5);
        clickUse();
        check(client.computeOnClient(mc -> mc.player.getMainHandItem().getCount() == 15), "plank not placed");
        input.releaseKey(o -> o.keyShift);
        client.runOnClient(mc -> mc.player.setYRot(0));
        input.holdKeyFor(o -> o.keyLeft, 3);
        client.waitTicks(4);
        var outer = position("extension");
        // A one-sided extension tilts the aircraft. Compare feet against the local deck plane.
        var local = server.computeOnServer(s -> BlackEscape.current().flight().local(outer.x, outer.y, outer.z));
        System.out.println("[deck9] extension in deck coordinates " + local);
        check(outer.x > 3.4 && Math.abs(local.y()) < .15, "extension did not carry walker");
        input.holdKeyFor(o -> o.keyRight, 6);
        client.waitTicks(4);
        input.pressKey(o -> o.keyHotbarSlots[1]);
        look(3.5, height, .5);
        input.pressKey(o -> o.keyAttack);
        client.waitTicks(6);
        check(client.computeOnClient(mc -> mc.player.getInventory().getItem(2).getCount() == 16), "lost cut plank");
        client.runOnClient(mc -> mc.player.setYRot(0));
        input.holdKeyFor(o -> o.keyLeft, 10);
        client.waitTicks(7);
        check(position("fall").y < height - 1, "still supported after cutting");
        check(server.computeOnServer(s -> BlackEscape.current().flight().aboard()) == 2, "fall still counted");
    }

    private void look(double x, double y, double z) {
        client.runOnClient(mc -> {
            Vec3 d = new Vec3(x, y, z).subtract(mc.player.getEyePosition());
            mc.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
            mc.player.setXRot((float) Math.toDegrees(Math.atan2(-d.y, Math.hypot(d.x, d.z))));
        });
        client.waitTicks(5);
    }

    private void clickUse() {
        client.getInput().pressKey(o -> o.keyUse);
        client.waitTicks(6);
    }

    private void command(String action) {
        client.runOnClient(mc -> mc.getConnection().sendCommand("black " + action));
        client.waitTicks(6);
    }

    private Vec3 position(String stage) {
        var feet = client.computeOnClient(mc -> mc.player.position());
        System.out.println("[deck9] " + stage + " " + feet + " crew " +
                server.computeOnServer(s -> BlackEscape.current().flight().crew().toString()));
        return feet;
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
