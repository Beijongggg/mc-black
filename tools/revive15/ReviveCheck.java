package dev.beijong.mcblack;

import java.util.ArrayList;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

public final class ReviveCheck implements FabricClientGameTest {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        System.out.println("[revive15] " + message);
    }

    private static void command(ServerPlayer player, String action) {
        player.level().getServer().getCommands().performPrefixedCommand(
                player.createCommandSourceStack(), "black " + action);
    }

    private Sortie mission;

    @Override public void runTest(ClientGameTestContext client) {
        var crew = new ArrayList<ScriptCrew>();
        ServerTickEvents.END_SERVER_TICK.register(s -> crew.forEach(ScriptCrew::tickConnection));
        try (var world = client.worldBuilder().adjustSettings(w -> w.setAllowCommands(true)).create()) {
            var server = world.getServer();
            world.getConnection().waitForChunksDownload();
            UUID id = client.computeOnClient(mc -> mc.player.getUUID());
            try {
                server.runOnServer(s -> {
                    var p = s.getPlayerList().getPlayer(id);
                    for (int i = 1; i <= 6; i++) crew.add(ScriptCrew.join(s, i));
                    p.setGameMode(GameType.SURVIVAL);
                    command(p, "start");
                    command(p, "assemble");
                    command(p, "pilot");
                    for (var mate : crew) mate.command(s, "board");
                    mission = BlackEscape.current();
                    check(mission.flight.aboard() == 7, "seven aboard");
                    mission.cargo.values().iterator().next().setItem(0, new ItemStack(Items.DIAMOND, 3));
                    p.getInventory().clearContent();
                    p.addItem(new ItemStack(Items.ENDER_PEARL, 2));
                    p.kill(s.overworld());
                    var drops = s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(-4, 158, -4, 4, 164, 5));
                    check(drops.stream().filter(i -> i.getItem().is(Items.ENDER_PEARL))
                            .mapToInt(i -> i.getItem().getCount()).sum() == 2, "two pearls dropped at death");
                });
                client.waitTicks(12);
                server.runOnServer(s -> {
                    var p = s.getPlayerList().getPlayer(id);
                    check(p.isAlive() && p.getInventory().isEmpty() && mission.flight.walking(id)
                            && p.getY() >= 159 && mission == BlackEscape.current(), "automatic respawn on original deck");
                    check(mission.cargo.values().iterator().next().getItem(0).getCount() == 3, "cargo retained");
                    crew.getFirst().command(s, "pilot");
                    check(mission.flight.pilot().equals(crew.getFirst().player().getUUID()), "new pilot takes over");
                });
                client.waitTicks(5);
                System.out.println("[revive15] " + client.takeScreenshot("respawn"));
            } finally {
                server.runOnServer(s -> {
                    crew.forEach(mate -> mate.disconnect(s));
                    crew.clear();
                });
            }
        }
        System.out.println("[revive15] PASS");
    }
}
