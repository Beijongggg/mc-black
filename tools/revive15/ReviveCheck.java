package dev.beijong.mcblack;

import java.util.ArrayList;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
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
                    var rotor = new BlockPos(8, 164, 0);
                    s.overworld().setBlock(rotor, Blocks.BARREL.defaultBlockState(), 2);
                    BlackEscape.placed(p, rotor);
                    ((net.minecraft.world.Container) s.overworld().getBlockEntity(rotor))
                            .setItem(0, new ItemStack(Items.COAL));
                    s.overworld().setBlock(new BlockPos(-2, 159, -2), Blocks.OAK_PLANKS.defaultBlockState(), 2);
                    for (int z = -2; z <= -1; z++) {
                        var stone = new BlockPos(-3, 159, z);
                        s.overworld().setBlock(stone, Blocks.STONE.defaultBlockState(), 2);
                        BlackEscape.placed(p, stone);
                    }
                    command(p, "assemble");
                    command(p, "pilot");
                    for (var mate : crew) mate.command(s, "board");
                    mission = BlackEscape.current();
                    check(mission.flight.aboard() == 7, "seven aboard");
                    // One member steps out. A late participant may neither take their spot nor grab the rope.
                    crew.getLast().command(s, "leave");
                    var visitor = ScriptCrew.join(s, 7);
                    try {
                        visitor.player().teleportTo(-3, 159, 0);
                        visitor.command(s, "board");
                        check(mission.flight.aboard() == 6, "eighth player cannot substitute for a missing crew member");
                        command(p, "ladder");
                        visitor.verticalInput(true, false);
                        mission.tick();
                        check(!mission.climbing(visitor.player().getUUID()), "rope remains reserved for original crew");
                        command(p, "haul");
                    } finally {
                        visitor.disconnect(s);
                    }
                    crew.getLast().command(s, "board");
                    check(mission.flight.aboard() == 7, "original member can board again");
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
                client.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(true));
                client.waitTicks(6);
                System.out.println("[revive15] " + client.takeScreenshot("respawn"));
                server.runOnServer(s -> {
                    var collector = crew.getLast().player();
                    crew.getLast().command(s, "leave");
                    collector.getInventory().clearContent();
                    var pearls = s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(-10, 158, -10, 11, 165, 11))
                            .stream().filter(item -> item.getItem().is(Items.ENDER_PEARL)).findFirst().orElseThrow();
                    collector.teleportTo(pearls.getX(), pearls.getY(), pearls.getZ());
                    pearls.setNoPickUpDelay(); // stage the end of the vanilla pickup delay
                    pearls.playerTouch(collector);
                    check(collector.getInventory().countItem(Items.ENDER_PEARL) == 2 && pearls.isRemoved(),
                            "scripted return and pickup without duplication");
                    collector.teleportTo(-3, 159, 0);
                    crew.getLast().command(s, "board");
                    for (var mate : crew) {
                        mate.player().setGameMode(GameType.SURVIVAL);
                        mate.player().getInventory().clearContent();
                    }
                    var mechanic = crew.get(1).player();
                    var flight = mission.flight;
                    var cargo = mission.cargo.values().iterator().next();
                    var site = new Flight.Point(.5, 160, 32.5);
                    flight.relocate(site);
                    flight.restart(0);
                    mission.tick();
                    check(flight.position().equals(site), "no retreat outside fog");
                    for (int i = 0; i < 5000; i++) mission.pursuit.advance(Chase.OVERWORLD, true);
                    cargo.setItem(1, new ItemStack(Items.COAL));
                    mission.tick();
                    check(mission.pursuit.inFog(site) && flight.position().equals(site), "fuel in cargo prevents retreat");
                    mechanic.addItem(cargo.removeItem(1, 1));
                    mission.tick();
                    check(flight.position().equals(site), "fuel carried prevents retreat");
                    mechanic.getInventory().clearContent();
                    var plank = new BlockPos(-3, -1, 0);
                    mission.blocks.put(plank, Blocks.OAK_PLANKS.defaultBlockState());
                    mission.tick();
                    check(flight.position().equals(site), "plank prevents retreat");
                    Vec3 d = new Vec3(-2.5, 160, 32.5).subtract(mechanic.getEyePosition());
                    mechanic.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
                    mechanic.setXRot((float) Math.toDegrees(Math.atan2(-d.y, Math.hypot(d.x, d.z))));
                    command(mechanic, "cut");
                    check(!mission.blocks.containsKey(plank) && mechanic.getMainHandItem().is(Items.OAK_PLANKS),
                            "emergency plank cut");
                    command(mechanic, "fuel");
                    check(flight.fuelHeat() == 3000 && mechanic.getMainHandItem().isEmpty(), "one plank burned once");
                    mission.tick();
                    check(flight.position().equals(site), "refuelled in place");
                    var hidden = new BlockPos(-2, -1, -2);
                    var rotor = mission.cargo.get(new BlockPos(8, 4, 0));
                    check(rotor.countItem(Items.COAL) == 1 && mission.blocks.get(hidden).is(Blocks.OAK_PLANKS)
                            && Deck.canDetach(mission.blocks.keySet(), hidden), "only inaccessible fuel remains");
                    flight.restart(0);
                    crew.getLast().command(s, "leave");
                    for (int i = 0; i < 5 && flight.fuelHeat() == 0; i++) mission.tick();
                    check(flight.position().equals(new Flight.Point(.5, 160, .5)) && flight.aboard() == 7
                            && mission == BlackEscape.current(), "same aircraft and seven back at entry");
                    check(cargo.isEmpty() && rotor.isEmpty() && !mission.pursuit.inFog(site) && flight.fuelHeat() == 27 * 800,
                            "reserves lost, first yard fuel only, pursuit reset");
                    command(mechanic, "pilot");
                    for (int i = 0; i < 60; i++)
                        flight.tick(flight.pilot(), new Flight.Controls(0, 0, true, false, 0), mission);
                    check(flight.airborne(), "relaunched");
                });
                client.waitTicks(10);
                System.out.println("[revive15] " + client.takeScreenshot("retreat"));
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
