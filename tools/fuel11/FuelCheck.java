package dev.beijong.mcblack;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

public final class FuelCheck implements FabricClientGameTest {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        System.out.println("[fuel11] " + message);
    }

    private static void command(ServerPlayer player, String action) {
        player.level().getServer().getCommands().performPrefixedCommand(
                player.createCommandSourceStack(), "black " + action);
    }

    @Override public void runTest(ClientGameTestContext client) {
        try (var world = client.worldBuilder().adjustSettings(w -> w.setAllowCommands(true)).create()) {
            var server = world.getServer();
            world.getConnection().waitForChunksDownload();
            server.runOnServer(s -> {
                var player = s.overworld().players().getFirst();
                player.setGameMode(GameType.SURVIVAL);
                command(player, "start");
                command(player, "assemble");
                var mission = BlackEscape.current();
                var flight = mission.flight();
                int start = flight.fuelHeat();
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
                command(player, "fuel");
                check(flight.fuelHeat() == start && player.getMainHandItem().is(Items.STONE), "stone refused");
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL, 2));
                command(player, "fuel");
                check(flight.fuelHeat() == start + 16000 && player.getMainHandItem().getCount() == 1,
                        "one coal consumed beside aircraft");
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LAVA_BUCKET));
                command(player, "fuel");
                check(flight.fuelPercent() == 100 && player.getMainHandItem().is(Items.BUCKET), "empty bucket returned");
            });
        }
        System.out.println("[fuel11] PASS");
    }
}
