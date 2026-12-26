package dev.beijong.mcblack;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;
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

    private static void fly(Sortie mission, int ticks, int forward, boolean up, boolean down) {
        var flight = mission.flight();
        var input = new Flight.Controls(forward, 0, up, down, 0);
        for (int i = 0; i < ticks; i++) flight.tick(flight.pilot(), input, mission);
    }

    // Accelerate flight only. Stage ground travel, trigger the inward step, use both real menus.
    private static void delivery(Sortie mission, ServerPlayer player) {
        var flight = mission.flight();
        flight.restart(120);
        command(player, "pilot");
        fly(mission, 60, 0, true, false);
        fly(mission, 292, 1, false, false);
        fly(mission, 16, 0, false, false);
        fly(mission, 150, 0, false, true);
        var p = flight.position();
        check(flight.landed() && Math.abs(p.z() - 190.5) < 1 && p.y() == 126, "landed " + p);
        command(player, "leave");
        var box = (ChestBlockEntity) player.level().getBlockEntity(new BlockPos(-11, 125, 190));
        player.teleportTo(-9.5, 125, 190.5);
        player.openMenu(box);
        int amount = box.getItem(0).getCount();
        check(player.containerMenu.quickMoveStack(player, 0).is(Items.COAL), "took coal from ground chest");
        player.closeContainer();
        var cargo = mission.cargo.values().iterator().next();
        check(box.getItem(0).isEmpty() && cargo.isEmpty(), "no automatic delivery");
        player.teleportTo(p.x() - 2.6, 125, p.z());
        player.setYRot(-90);
        player.setLastClientInput(new Input(true, false, false, false, false, false, false));
        mission.tick();
        player.setLastClientInput(Input.EMPTY);
        check(flight.walking(player.getUUID()), "walked into right door");
        Vec3 d = new Vec3(p.x() - 1, p.y() + .5, p.z() - 3).subtract(player.getEyePosition());
        player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        player.setXRot((float) Math.toDegrees(Math.atan2(-d.y, Math.hypot(d.x, d.z))));
        command(player, "use");
        check(player.containerMenu instanceof ChestMenu, "opened shared barrel");
        var menu = player.containerMenu;
        for (int i = 27; i < menu.slots.size(); i++) {
            if (menu.getSlot(i).getItem().is(Items.COAL)) menu.quickMoveStack(player, i);
        }
        player.closeContainer();
        check(cargo.getItem(0).is(Items.COAL) && cargo.getItem(0).getCount() == amount, "handed in " + amount);
        command(player, "pilot");
        fly(mission, 70, 0, true, false);
        check(flight.airborne() && flight.position().y() > 127, "relaunched from first yard");
        int previous = flight.fuelHeat();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OAK_PLANKS));
        command(player, "fuel");
        check(player.getMainHandItem().isEmpty() && flight.fuelHeat() == previous + 3000, "used plank in flight");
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
                for (var pos : new BlockPos[]{new BlockPos(-11, 125, 190), new BlockPos(-3, 140, 420),
                        new BlockPos(-19, 155, 538)}) {
                    check(s.overworld().getBlockEntity(pos) instanceof ChestBlockEntity box
                            && box.getItem(0).is(Items.COAL), "stocked " + pos);
                }
                delivery(mission, player);
            });
        }
        System.out.println("[fuel11] PASS");
    }
}
