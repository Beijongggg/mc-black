package dev.beijong.mcblack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class CampaignCheck implements FabricClientGameTest {
    private final List<ScriptCrew> crew = new ArrayList<>();
    private ClientGameTestContext client;
    private TestServerContext server;
    private Sortie aircraft;
    private UUID id;
    private final boolean retreat = Boolean.getBoolean("mcblack.retreat");
    private volatile String hud = "";
    private Map<BlockPos, BlockState> built;
    private Set<UUID> manifest;
    private volatile int rotorChanges;
    private Level lastRotorWorld;
    private long lastRotorNanos;
    private volatile int serverTicks;
    private int previousRotorTick;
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
            client.getInput().resizeWindow(1152, 648);
            client.runOnClient(mc -> {
                mc.options.guiScale().set(2);
                mc.getSoundManager().addListener((sound, event, radius, relative) -> {
                    if (!sound.getIdentifier().getPath().equals("entity.phantom.flap") || mc.level == null) return;
                    long now = System.nanoTime();
                    int tick = serverTicks;
                    if (lastRotorWorld != null && lastRotorWorld.dimension() != mc.level.dimension()) {
                        rotorChanges++;
                        log("rotor sound events across worlds: " + (now - lastRotorNanos) / 1_000_000 + " ms apart, "
                                + (tick - previousRotorTick) + " intervening server tick ends");
                    }
                    lastRotorWorld = mc.level;
                    lastRotorNanos = now;
                    previousRotorTick = tick;
                });
            });
            try {
                server.runOnServer(s -> {
                    for (int i = 1; i <= 6; i++) crew.add(ScriptCrew.join(s, i));
                });
                client.waitFor(mc -> mc.level.players().size() == 7, 120);
                command("start");
                client.waitTicks(12);
                server.runOnServer(s -> {
                    aircraft = BlackEscape.current();
                    aircraft.player(id).setGameMode(GameType.SURVIVAL);
                });
                if (retreat) retreatTest();
                else campaign();
            } finally {
                server.runOnServer(s -> {
                    crew.forEach(bot -> bot.disconnect(s));
                    crew.clear();
                });
            }
        }
        log("PASS");
    }

    private void campaign() {
        assemble();
        takeoff();
        nether();
        wide(145);
        skipNarrow();
        descend();
        click(3, 1, 1);
        perish();
        wide(465);
        descend();
        click(-3, 2, 1);
        server.runOnServer(s -> aircraft.player(id).teleportTo(.5, 60, 543.5));
        client.waitTicks(5);
        client.getInput().lookAt(0, 15);
        capture("last-pearl");
        server.runOnServer(s -> aircraft.player(id).teleportTo(.5, 60, 545.5));
        client.waitTicks(5);
        click(0, 3, 0);
        client.getInput().lookAt(0, -35);
        client.waitTicks(62);
        capture("opened");
        returnToDeck();
        server.runOnServer(s -> stepOutside());
        client.getInput().lookAt(0, 4);
        client.waitTicks(8);
        cross(true);
        client.waitTicks(35);
        capture("island");
    }

    private void assemble() {
        var panel = new BlockPos(-2, 160, -2);
        var input = client.getInput();
        input.lookAt(panel);
        client.waitTicks(3);
        input.holdKey(o -> o.keyAttack);
        try {
            client.waitFor(mc -> mc.level.getBlockState(panel).isAir(), 80);
        } finally {
            input.releaseKey(o -> o.keyAttack);
        }
        input.pressKey(o -> o.keyHotbarSlots[2]);
        input.lookAt(panel.below());
        client.waitTicks(4);
        input.pressKey(o -> o.keyUse);
        client.waitTicks(6);
        server.runOnServer(s -> {
            // Extend the player's new plank with the three walkable blocks from the #16 fixture.
            for (int x = -3; x >= -5; x--) {
                var pos = new BlockPos(x, 159, -1);
                s.overworld().setBlock(pos, Blocks.OAK_PLANKS.defaultBlockState(), 2);
                BlackEscape.placed(aircraft.player(id), pos);
            }
            var barrel = (Container) s.overworld().getBlockEntity(BARREL.above(160));
            barrel.setItem(4, new ItemStack(Items.COAL, 11));
        });
        capture("modified");
        command("assemble");
        server.runOnServer(s -> {
            built = Map.copyOf(aircraft.blocks);
            var plank = built.get(new BlockPos(-3, -1, -2));
            check(plank != null && plank.is(Blocks.OAK_PLANKS), "missing player addition");
            check(built.containsKey(PLANK) && built.get(PLANK).is(Blocks.OAK_PLANKS), "missing added plank");
            check(!built.containsKey(new BlockPos(-2, 0, -2)), "removed panel reappeared");
            check(aircraft.cargo.get(BARREL).countItem(Items.COAL) == 11, "cargo missing");
            log("assembled " + built.size() + " blocks with oak extension and 11 coal");
        });
    }

    private void takeoff() {
        command("board");
        server.runOnServer(s -> {
            for (int i = 0; i < crew.size(); i++) crew.get(i).command(s, i == 0 ? "pilot" : i == 1 ? "copilot" : "board");
            check(aircraft.flight.aboard() == 7, "7 on deck");
            if (manifest == null) manifest = Set.copyOf(aircraft.flight.crew().keySet());
            crew.getFirst().player().setYRot(0);
            crew.getFirst().verticalInput(true, false);
        });
        client.waitTicks(68);
        server.runOnServer(s -> {
            crew.getFirst().verticalInput(false, false);
            check(aircraft.flight.airborne(), "pilot takeoff");
            log("lift " + aircraft.flight.position() + " " + aircraft.status());
        });
    }

    // Local steps on the live moving deck. The first cabin spot and the right sill
    // are both on Z=0. The oak extension is the adjacent row, Z=-1.
    private void stepOutside() {
        var f = aircraft.flight;
        Flight.Deck deck = (x, y, z) -> aircraft.blocks.containsKey(new BlockPos(x, y, z));
        var steps = (int) Math.round((f.crew().get(id).x() + 5) * 5);
        for (int i = 0; i < 5; i++) f.walk(id, -1, 0, f.yaw(), false, deck);
        for (int i = 0; i < steps; i++) f.walk(id, 0, -1, f.yaw(), false, deck);
        check(f.crew().get(id).x() < -4.5, "stand on the added platform");
    }

    private void nether() {
        server.runOnServer(s -> {
            var f = aircraft.flight;
            f.holdAt(new Flight.Point(.5, 145, 661.5));
            stepOutside();
            crew.getFirst().command(s, "ladder");
        });
        client.getInput().lookAt(-7, 5);
        client.waitTicks(20);
        capture("rift");
        client.waitTicks(45);
        capture("parting");
        cross(false);
        client.getInput().lookAt(-12, 16);
        server.runOnServer(s -> pilot(true));
        client.waitTicks(60);
        server.runOnServer(s -> {
            pilot(false);
            check(aircraft.flight.position().z() > 30, "still controllable after first gate");
        });
        capture("nether-cruise");
    }

    private Map<UUID, Flight.Point> aboard;
    private Flight.Point lastApproach, exit, coast;
    private double entryYaw, exitYaw;

    private void pilot(boolean forward) {
        var input = new Input(forward, false, false, false, false, false, false);
        crew.getFirst().player().connection.handlePlayerInput(new ServerboundPlayerInputPacket(input));
    }

    private ServerLevel source;

    private void cross(boolean end) {
        int previousSounds = rotorChanges;
        server.runOnServer(s -> {
            check(aircraft.flight.aboard() == 7 && aircraft.ladder.deployed(), "seven and ladder before crossing");
            aboard = Map.copyOf(aircraft.flight.crew());
            check(aboard.keySet().equals(manifest), "the same seven who left the helipad");
            source = aircraft.level;
            lastApproach = exit = coast = null;
            crew.getFirst().player().setYRot(3);
            pilot(true);
        });
        var destination = end ? Level.END : Level.NETHER;
        client.waitFor(mc -> mc.level != null && mc.level.dimension() == destination, 600);
        client.waitFor(mc -> mc.level != null && mc.level.players().size() == 7, 300);
        client.waitTicks(25);
        capture(end ? "end" : "nether");
        log("exit client " + hud);
        check(rotorChanges > previousSounds, "received rotor events on both sides");
        server.runOnServer(s -> {
            var f = aircraft.flight;
            var level = aircraft.level;
            check(level == s.getLevel(destination) && BlackEscape.current() == aircraft, "original aircraft");
            check(f.crew().equals(aboard) && aircraft.blocks.equals(built), "unchanged local crew and platform");
            var box = aircraft.cargo.get(BARREL);
            check(retreat ? box.isEmpty() : box.countItem(Items.COAL) == 11, "barrel contents");
            check(aircraft.ladder.deployed() && aircraft.ladder.length() > 15, "lost ladder");
            for (var uuid : aboard.keySet()) {
                var player = aircraft.player(uuid);
                check(player != null && player.isAlive() && !player.isChangingDimension(), "ACK " + uuid);
                check(source.getPlayerByUUID(uuid) == null, "abandoned crew member");
                var p = f.passenger(uuid);
                check(player.distanceToSqr(p.x(), p.y(), p.z()) < .5, "not on deck " + uuid);
            }
            int count = 0;
            for (var entity : source.getAllEntities())
                check(!(entity instanceof FlightPiece), "left behind a projection");
            for (var entity : level.getAllEntities()) if (entity instanceof FlightPiece) count++;
            check(count == built.size() + 2 + 36, "body + seats + extended ladder " + count);
            var target = end ? new Flight.Point(.5, 100, -111.5) : new Flight.Point(.5, 75, .5);
            check(Math.abs(lastApproach.z() - (end ? 550.5 : 700.5)) < .7, "entered from approach");
            check(exit.equals(target) && coast.z() > target.z() + .5, "lost forward speed");
            check(Math.abs(entryYaw - 3) < .2 && Math.abs(exitYaw - entryYaw) < .2, "lost heading");
            var from = end ? new BlockPos(-16, 86, -128) : new BlockPos(-16, 59, -16);
            var through = end ? new BlockPos(16, 114, -65) : new BlockPos(16, 85, 64);
            for (var pos : BlockPos.betweenClosed(from, through)) {
                if (!level.getBlockState(pos).isAir()) throw new AssertionError("exit obstruction " + pos);
            }
            log("same aircraft, " + count + " projections, 7 ACKs, " + box.countItem(Items.COAL)
                    + " coal, ladder foot " + aircraft.ladder.foot()
                    + ", clear " + from + " to " + through + ", " + aircraft.status());
            source = null;
        });
        check(hud.contains("7/7") && hud.contains(end ? "整备台" : "末地门"), hud);
        check(client.computeOnClient(mc -> {
            boolean plank = false, rung = false;
            for (var entity : mc.level.entitiesForRendering()) {
                if (entity instanceof Display.BlockDisplay part && part.blockRenderState() != null
                        && part.position().distanceTo(mc.player.position()) < 6) {
                    var block = part.blockRenderState().blockState();
                    plank |= block.is(Blocks.OAK_PLANKS);
                    rung |= block.is(Blocks.BIRCH_PLANKS);
                }
            }
            return (retreat || plank) && rung;
        }), "client cannot see plank and ladder");
    }

    private static final Flight.Point PICKUP = new Flight.Point(3.5, 74, 544.5);
    private static final BlockPos NARROW = new BlockPos(-3, 60, 303);

    private void skipNarrow() {
        server.runOnServer(s -> {
            stepOutside();
            aircraft.flight.holdAt(new Flight.Point(.5, 75, 286.5));
            crew.getFirst().player().setYRot(0);
        });
        client.getInput().lookAt(-6, 47);
        client.waitTicks(28);
        log("before narrow " + hud);
        check(hud.contains("窄台"), hud);
        capture("narrow");
        server.runOnServer(s -> pilot(true));
        client.waitTicks(82);
        server.runOnServer(s -> {
            pilot(false);
            var f = aircraft.flight;
            check(f.airborne() && f.position().z() > 325 && f.aboard() == 7, "overflew narrow platform");
            check(((Container) aircraft.level.getBlockEntity(NARROW)).countItem(Items.ENDER_PEARL) == 2,
                    "narrow chest untouched");
            log("skipped narrow " + f.position() + " " + aircraft.status());
            Flight.Deck deck = (x, y, z) -> aircraft.blocks.containsKey(new BlockPos(x, y, z));
            for (int i = 0; i < 30; i++) f.walk(id, 0, 1, f.yaw(), false, deck);
            for (int i = 0; i < 5; i++) f.walk(id, 1, 0, f.yaw(), false, deck);
        });
    }

    // Stage only the cruise legs and the walk between the right door and the chest.
    private void wide(int z) {
        var chest = new BlockPos(-11, 59, z);
        server.runOnServer(s -> {
            crew.getFirst().command(s, "haul");
            crew.getFirst().player().setYRot(0);
            aircraft.flight.holdAt(new Flight.Point(.5, 65, z + .5));
        });
        client.getInput().lookAt(90, 35);
        client.waitTicks(12);
        server.runOnServer(s -> crew.getFirst().verticalInput(false, true));
        client.waitTicks(33);
        server.runOnServer(s -> {
            crew.getFirst().verticalInput(false, false);
            var f = aircraft.flight;
            log("at wide " + f.position() + " " + aircraft.status());
            check(f.landed() && f.position().y() == 60 && f.aboard() == 7, "landed on wide platform");
            check(((Container) aircraft.level.getBlockEntity(chest)).countItem(Items.ENDER_PEARL) == 2,
                    "two backup pearls");
        });
        command("leave");
        server.runOnServer(s -> aircraft.player(id).teleportTo(-9.5, 59, z + .5));
        client.waitTicks(10);
        var input = client.getInput();
        input.lookAt(chest);
        client.waitTicks(5);
        input.pressKey(o -> o.keyUse);
        client.waitTicks(7);
        client.runOnClient(mc -> {
            var menu = mc.player.containerMenu;
            check(menu instanceof ChestMenu && menu.getSlot(8).getItem().is(Items.ENDER_PEARL), "opened wide chest");
            mc.gameMode.handleContainerInput(menu.containerId, 8, 0, ContainerInput.QUICK_MOVE, mc.player);
        });
        client.waitTicks(6);
        capture("wide-" + z);
        client.runOnClient(mc -> mc.player.closeContainer());
        client.waitTicks(4);
        server.runOnServer(s -> {
            var player = aircraft.player(id);
            check(((Container) aircraft.level.getBlockEntity(chest)).countItem(Items.ENDER_PEARL) == 0
                    && player.getInventory().countItem(Items.ENDER_PEARL) == 2, "took two pearls");
            log("collected two from " + chest + " remaining 0, hand luggage 2");
            player.teleportTo(-2.5, 59, z + .5);
        });
        client.waitTicks(4);
        takeoff();
    }

    private void descend() {
        server.runOnServer(s -> {
            var f = aircraft.flight;
            f.holdAt(PICKUP);
            // The collector returned to the first cabin spot. Walk to the right sill.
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
            check(aircraft.flight.aboard() == 6 && !aircraft.climbing(id) && Math.abs(player.getY() - 60) < .2,
                    "ladder descent");
            player.teleportTo(.5, 60, 543.5);
        });
        client.waitTicks(8);
        input.pressKey(o -> o.keyHotbarSlots[8]);
        input.lookAt(0, 15);
        capture("sockets");
        server.runOnServer(s -> aircraft.player(id).teleportTo(.5, 60, 545.5));
        client.waitTicks(6);
    }

    private void perish() {
        server.runOnServer(s -> {
            var p = aircraft.player(id);
            var level = aircraft.level;
            check(p.getMainHandItem().is(Items.ENDER_PEARL) && p.getMainHandItem().getCount() == 1,
                    "carrying one spare pearl");
            // Stay clear of the return route so that random vanilla drops can't
            // accidentally refill the hand before we use the replacements.
            p.teleportTo(5.5, 60, 548.5);
            p.kill(level);
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(4, 59, 547, 7, 64, 550));
            check(drops.stream().filter(i -> i.getItem().is(Items.ENDER_PEARL))
                    .mapToInt(i -> i.getItem().getCount()).sum() == 1, "dropped one pearl on frame");
            log("dropped one pearl at " + p.position() + " " + aircraft.status());
        });
        client.waitTicks(20);
        client.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.NETHER && mc.player.isAlive(), 240);
        server.runOnServer(s -> {
            var p = aircraft.player(id);
            var f = aircraft.flight;
            var target = f.passenger(id);
            check(p.isAlive() && p.getInventory().isEmpty() && f.walking(id)
                    && p.distanceToSqr(target.x(), target.y(), target.z()) < .5 && f.aboard() == 7,
                    "automatic Nether respawn on original aircraft with no personal possessions");
            check(aircraft == BlackEscape.current() && aircraft.blocks.equals(built) &&
                    aircraft.cargo.get(BARREL).countItem(Items.COAL) == 11, "shared reserves intact");
            check(aircraft.status().contains("1/3") && aircraft.level.getBlockState(new BlockPos(3, 60, 547))
                    .is(Blocks.SEA_LANTERN), "X=3 socket still lit");
            log("respawn on deck " + p.position() + " empty pockets, 11 coal, X=3 socket lit " + aircraft.status());
        });
        capture("respawn");
    }

    private void click(int x, int filled, int remaining) {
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
            check(state.is(Blocks.SEA_LANTERN) && pearls == remaining, "clicked pearl " + x);
            check(aircraft.status().contains(filled + "/3") && aircraft.level.dimension() == Level.NETHER, "manual opening");
        });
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

    private void returnToDeck() {
        blocked(false);
        server.runOnServer(s -> {
            var foot = aircraft.ladder.foot();
            log("ladder foot " + foot);
            aircraft.player(id).teleportTo(foot.x(), 60, foot.z());
        });
        client.waitTicks(5);
        var input = client.getInput();
        input.lookAt(8, 50);
        input.holdKeyFor(o -> o.keyJump, 16);
        client.waitTicks(5);
        check(server.computeOnServer(s -> aircraft.climbing(id)), "grabbed rope from frame");
        capture("hanging");
        blocked(true);
        input.holdKeyFor(o -> o.keyJump, 73);
        client.waitTicks(8);
        server.runOnServer(s -> {
            check(aircraft.flight.aboard() == 7 && !aircraft.climbing(id), "back on deck");
        });
        client.waitTicks(7);
        log("back on board " + hud);
        check(hud.contains("7/7") && hud.contains("3/3"), hud);
    }

    // Separate world. A detachable wooden extension or the coal from the main trip
    // would let the crew rescue the aircraft and would correctly prevent a retreat.
    private void retreatTest() {
        // Even a crew still modifying its airframe should have both structures waiting for it.
        int begin = serverTicks;
        client.waitFor(mc -> serverTicks - begin >= 180, 1200);
        server.runOnServer(s -> {
            check(s.overworld().getBlockState(new BlockPos(18, 145, 700)).is(Blocks.OBSIDIAN)
                    && s.overworld().getBlockState(new BlockPos(18, 145, 699)).is(Blocks.SHROOMLIGHT),
                    "Nether gate and red seam ready before takeoff");
            check(s.getLevel(Level.NETHER).getBlockState(new BlockPos(0, 60, 547)).is(Blocks.CONCRETE.black()),
                    "End ring sockets ready before takeoff");
            log("both frames ready while the helicopter is still on the pad");
        });
        command("assemble");
        takeoff();
        server.runOnServer(s -> {
            built = Map.copyOf(aircraft.blocks);
            var before = aircraft.flight.position();
            aircraft.flight.relocate(new Flight.Point(.5, 75, 392.5));
            check(aircraft.transfer(s.getLevel(Level.NETHER), before), "fixture transfer to Nether");
        });
        client.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.NETHER && mc.level.players().size() == 7, 1200);
        client.waitTicks(25);
        stagePlacer(1);
        click(3, 1, 0);
        // The corridor and outpost should be ready while the crew is still using the ring.
        var chest = EndStage.PAD.offset(-11, 1, 0);
        client.waitTicks(75);
        server.runOnServer(s -> {
            var end = s.getLevel(Level.END);
            check(end.getBlockEntity(chest) instanceof Container, "outpost missing while waiting for pearls");
            var reserve = (Container) end.getBlockEntity(chest);
            check(reserve.countItem(Items.BOW) == 7, "outpost stocked before crossing");
            reserve.removeItem(0, 1);
            log("outpost ready at 1/3, marked supply by removing one bow");
        });
        retreat(1);
        stagePlacer(2);
        click(-3, 2, 1);
        click(0, 3, 0);
        retreat(3);
        // No fresh pearls. Approach again with the exact crew who returned to the entrance.
        server.runOnServer(s -> {
            crew.getFirst().command(s, "pilot");
            crew.get(1).command(s, "copilot");
            crew.getFirst().player().setYRot(0);
            crew.getFirst().verticalInput(true, false);
        });
        client.waitTicks(68);
        server.runOnServer(s -> {
            crew.getFirst().verticalInput(false, false);
            check(aircraft.flight.airborne(), "relaunch on reserve");
            aircraft.flight.holdAt(new Flight.Point(.5, 75, 532.5));
            crew.getFirst().command(s, "ladder");
        });
        client.waitTicks(20);
        cross(true);
        server.runOnServer(s -> {
            var reserve = (Container) aircraft.level.getBlockEntity(chest);
            check(reserve.countItem(Items.BOW) == 6, "outpost was restocked on retreat or transit");
            log("original six bows remain after both retreats and crossing");
        });
    }

    private void stagePlacer(int pearls) {
        server.runOnServer(s -> {
            aircraft.flight.holdAt(PICKUP);
            aircraft.cargo.get(BARREL).setItem(0, new ItemStack(Items.DIAMOND, 3));
        });
        client.waitTicks(12);
        command("leave");
        server.runOnServer(s -> {
            var p = aircraft.player(id);
            p.teleportTo(.5, 60, 545.5);
            p.getInventory().setItem(8, new ItemStack(Items.ENDER_PEARL, pearls));
        });
        client.waitTicks(12);
        client.getInput().pressKey(o -> o.keyHotbarSlots[8]);
        client.waitTicks(4);
    }

    private void retreat(int pearls) {
        server.runOnServer(s -> {
            var f = aircraft.flight;
            check(f.aboard() == 6 && aircraft.cargo.get(BARREL).countItem(Items.DIAMOND) == 3, "loaded before retreat");
            for (var p : aircraft.level.players()) {
                p.getInventory().clearContent();
                p.setGameMode(GameType.SURVIVAL);
            }
            f.restart(0);
            for (int i = 0; i < 6000; i++) aircraft.pursuit.advance(Chase.NETHER, true);
            check(aircraft.pursuit.inFog(f.position()), "staged in Nether fog");
            aircraft.tick();
            check(BlackEscape.current() == aircraft && aircraft.level == s.getLevel(Level.NETHER)
                    && f.position().equals(new Flight.Point(.5, 75, .5)), "original aircraft at Nether entry");
            check(f.airborne() && !f.canBoard(f.position()), "retreat into open air must hover");
            check(f.aboard() == 7 && f.fuelHeat() == 16000 && aircraft.cargo.get(BARREL).isEmpty(),
                    "lost reserves, 20 seconds of fuel to first wide platform, seven back on board");
            check(aircraft.blocks.equals(built) && aircraft.status().contains(pearls + "/3"),
                    "kept airframe and pearl progress");
            for (var x : new int[]{3, -3, 0}) {
                var state = aircraft.level.getBlockState(new BlockPos(x, 60, 547));
                check(state.is(pearls == 3 || x == 3 ? Blocks.SEA_LANTERN : Blocks.CONCRETE.black()),
                        "socket after retreat " + x);
            }
            log("retreat " + f.position() + " 3 diamonds lost, fuel " + f.fuelHeat() + ", sockets retained " + aircraft.status());
        });
        client.waitTicks(15);
        check(hud.contains("7/7") && hud.contains(pearls + "/3"), hud);
        capture("retreat-" + pearls);
    }

    private void observe(MinecraftServer s) {
        serverTicks++;
        crew.forEach(ScriptCrew::tickConnection);
        if (source == null || crew.isEmpty()) return;
        var f = aircraft.flight;
        if (aircraft.level == source) {
            lastApproach = f.position();
            entryYaw = f.yaw();
        } else if (exit == null) {
            exit = f.position();
            exitYaw = f.yaw();
            pilot(false); // Release on the crossing tick. The next tick can only coast.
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

    private static void log(String msg) { System.out.println("[campaign21] " + msg); }
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
