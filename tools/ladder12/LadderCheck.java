package dev.beijong.mcblack.checks;

import dev.beijong.mcblack.BlackEscape;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class LadderCheck implements FabricClientGameTest {
    private final List<ScriptCrew> crew = new ArrayList<>();
    private ClientGameTestContext client;
    private TestServerContext server;
    private UUID id;
    private volatile boolean warning;

    @Override public void runTest(ClientGameTestContext context) {
        client = context;
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> {
            if (msg.getString().contains("梯上还有")) warning = true;
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            crew.forEach(ScriptCrew::tickConnection);
            var sortie = BlackEscape.current();
            if (sortie != null && !crew.isEmpty() && sortie.flight().position().y() > 173.5)
                crew.getFirst().verticalInput(false, false);
        });
        try (var world = client.worldBuilder().adjustSettings(w -> w.setAllowCommands(true)).create()) {
            server = world.getServer();
            world.getConnection().waitForChunksDownload();
            id = client.computeOnClient(mc -> mc.player.getUUID());
            server.runOnServer(s -> {
                for (int i = 1; i <= 6; i++) crew.add(ScriptCrew.join(s, i));
                s.overworld().players().getFirst().setGameMode(GameType.SURVIVAL);
            });
            try {
                command("start");
                command("assemble");
                server.runOnServer(s -> {
                    for (int i = 0; i < 5; i++) crew.get(i).command(s, i == 0 ? "pilot" : i == 1 ? "copilot" : "board");
                    crew.getFirst().player().setYRot(0);
                    crew.getFirst().verticalInput(true, false);
                });
                client.waitTicks(125);
                check(aboard() == 5 && server.computeOnServer(s -> BlackEscape.current().flight().position().y()) > 173,
                        "hover with five");
                server.runCommand("fill -5 159 -1 0 159 2 minecraft:blackstone");
                server.runOnServer(s -> {
                    var level = s.overworld();
                    var cache = new BlockPos(-5, 160, 0);
                    level.setBlockAndUpdate(cache, Blocks.BARREL.defaultBlockState());
                    ((Container) level.getBlockEntity(cache)).setItem(0, new ItemStack(Items.DIAMOND, 3));
                    crew.getFirst().command(s, "ladder");
                    level.getPlayerByUUID(id).teleportTo(-11, 159, .1);
                    crew.getLast().player().teleportTo(-1.93, 160, .24);
                });
                client.waitTicks(10);
                client.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(true));
                client.getInput().lookAt(-90, -26);
                shot("ground");
                server.runOnServer(s -> s.overworld().getPlayerByUUID(id).teleportTo(-2.95, 160, .15));
                client.waitTicks(6);
                client.getInput().lookAt(-90, -56);
                client.getInput().holdKeyFor(o -> o.keyJump, 14);
                client.waitTicks(4);
                check(server.computeOnServer(s -> BlackEscape.current().climbing(id)) && aboard() == 5,
                        "client hanging outside crew");
                server.runOnServer(s -> crew.getFirst().command(s, "haul"));
                shot("hanging");
                check(warning, "haul warning");
                client.getInput().holdKeyFor(o -> o.keyJump, 76);
                client.waitTicks(5);
                check(aboard() == 6, "client on deck");
                server.runOnServer(s -> crew.getLast().verticalInput(true, false));
                client.waitTicks(18);
                check(aboard() == 6 && server.computeOnServer(s -> BlackEscape.current().climbing(crew.getLast().player().getUUID())),
                        "last player hanging");
                client.waitTicks(65);
                server.runOnServer(s -> crew.getLast().verticalInput(false, false));
                check(aboard() == 7, "seven aboard");
                client.getInput().lookAt(-90, 0);
                shot("seven");
                client.getInput().holdKey(o -> o.keyShift);
                client.getInput().holdKeyFor(o -> o.keyJump, 6);
                client.waitTicks(75);
                client.getInput().releaseKey(o -> o.keyShift);
                client.waitTicks(5);
                check(aboard() == 6 && Math.abs(position().y - 160) < .1, "landed on narrow platform");
                client.getInput().lookAt(new BlockPos(-5, 160, 0));
                takeOrStore(true);
                client.getInput().holdKeyFor(o -> o.keyJump, 85);
                client.waitTicks(5);
                check(aboard() == 7, "climbed back from supply run");
                var p = server.computeOnServer(s -> BlackEscape.current().flight().world(-1, .5, -3));
                client.runOnClient(mc -> {
                    Vec3 d = new Vec3(p.x(), p.y(), p.z()).subtract(mc.player.getEyePosition());
                    mc.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
                    mc.player.setXRot((float) Math.toDegrees(Math.atan2(-d.y, Math.hypot(d.x, d.z))));
                });
                takeOrStore(false);
                command("haul");
            } finally {
                server.runOnServer(s -> {
                    crew.forEach(bot -> bot.disconnect(s));
                    crew.clear();
                });
            }
        }
        System.out.println("[ladder12] PASS");
    }

    private void takeOrStore(boolean take) {
        client.waitTicks(6);
        client.getInput().pressKey(o -> o.keyUse);
        client.waitTicks(8);
        check(client.computeOnClient(mc -> mc.player.containerMenu instanceof ChestMenu), "barrel opened");
        client.runOnClient(mc -> {
            var menu = mc.player.containerMenu;
            for (int i = take ? 0 : 27; i < menu.slots.size(); i++) {
                if (menu.getSlot(i).getItem().is(Items.DIAMOND)) {
                    mc.gameMode.handleContainerInput(menu.containerId, i, 0, ContainerInput.QUICK_MOVE, mc.player);
                    return;
                }
            }
            throw new AssertionError("missing diamonds");
        });
        client.waitTicks(6);
        check(server.computeOnServer(s -> {
            var player = s.getPlayerList().getPlayers().stream().filter(v -> v.getUUID().equals(id)).findFirst().orElseThrow();
            var stack = player.containerMenu.getSlot(0).getItem();
            return take ? stack.isEmpty() : stack.is(Items.DIAMOND) && stack.getCount() == 3;
        }), take ? "took diamonds" : "stored three diamonds");
        shot(take ? "pickup" : "deposit");
        client.runOnClient(mc -> mc.player.closeContainer());
        client.waitTicks(5);
    }

    private int aboard() { return server.computeOnServer(s -> BlackEscape.current().flight().aboard()); }
    private Vec3 position() { return client.computeOnClient(mc -> mc.player.position()); }

    private void shot(String name) {
        client.waitTicks(5);
        System.out.println("[ladder12] " + client.takeScreenshot(name) + " " + position());
    }

    private void command(String action) {
        client.runOnClient(mc -> mc.getConnection().sendCommand("black " + action));
        client.waitTicks(6);
    }

    private void check(boolean ok, String message) {
        System.out.println("[ladder12] " + message + " " + ok + " " + position() + " aboard=" + aboard());
        if (!ok) throw new AssertionError(message);
    }
}
