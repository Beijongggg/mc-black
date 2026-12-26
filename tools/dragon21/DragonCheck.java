package dev.beijong.mcblack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class DragonCheck implements FabricClientGameTest {
    private final List<ScriptCrew> crew = new ArrayList<>();
    private ClientGameTestContext client;
    private TestServerContext server;
    private Sortie aircraft;
    private UUID id;
    private volatile String hud = "";
    private Map<BlockPos, BlockState> built;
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
                var part = System.getenv("MCBLACK_DRAGON_PART");
                if ("ladder".equals(part)) {
                    ladderHud();
                } else {
                    equip();
                    if (!"melee".equals(part)) {
                        flyby();
                        tower();
                    }
                    land();
                    melee();
                    victory();
                }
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
            crew.forEach(bot -> bot.player().setGameMode(GameType.SURVIVAL));
            var pilot = crew.getFirst().player();
            for (int x = -3; x >= -5; x--) {
                var pos = new BlockPos(x, 159, -1);
                s.overworld().setBlock(pos, Blocks.OAK_PLANKS.defaultBlockState(), 2);
                BlackEscape.placed(pilot, pos);
            }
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
            var end = s.getLevel(Level.END);
            EndStage.build(end);
            var before = aircraft.flight.position();
            aircraft.flight.relocate(new Flight.Point(.5, 80, -89.5));
            check(aircraft.transfer(end, before), "fixture transfer");
        });
        client.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.END && mc.level.players().size() == 7, 1200);
        client.waitTicks(25);
        log("on pad " + hud);
        check(hud.contains("整备台") && hud.contains("7/7"), hud);
    }

    private static final BlockPos STOCK = new BlockPos(-11, 79, -90);

    private void hangingHud() {
        log("hanging overlay " + hud);
        check(hud.contains("6/7") && hud.contains("还差1人"), "hanging overlay " + hud);
    }

    private void ladderHud() {
        server.runOnServer(s -> crew.getFirst().verticalInput(true, false));
        client.waitTicks(70);
        server.runOnServer(s -> {
            crew.getFirst().verticalInput(false, false);
            aircraft.flight.holdAt(new Flight.Point(.5, 87, -89.5));
            walk(0, -1, 15);
            crew.getFirst().command(s, "ladder");
        });
        client.waitTicks(14);
        var input = client.getInput();
        input.lookAt(0, 52);
        for (String action : List.of("back", "leave")) {
            input.holdKey(o -> o.keyShift);
            input.holdKeyFor(o -> o.keyJump, 4);
            input.releaseKey(o -> o.keyShift);
            client.waitTicks(9);
            check(server.computeOnServer(s -> aircraft.climbing(id)), "hanging");
            capture("hanging-" + action);
            hangingHud();
            if (action.equals("back")) {
                input.holdKeyFor(o -> o.keyJump, 14);
                client.waitTicks(6);
                log("on deck overlay " + hud);
                check(hud.contains("7/7") && !hud.contains("还差"), "on deck overlay " + hud);
            } else {
                command("leave");
                log("released overlay " + hud);
                check(hud.isEmpty() && !server.computeOnServer(s -> aircraft.climbing(id)), "released overlay " + hud);
            }
        }
    }

    private void equip() {
        command("leave");
        server.runOnServer(s -> {
            var stock = (Container) aircraft.level.getBlockEntity(STOCK);
            check(stock.countItem(Items.BOW) == 7 && stock.countItem(Items.IRON_SWORD) == 7 &&
                    stock.countItem(Items.IRON_PICKAXE) == 7 && stock.countItem(Items.ARROW) == 256, "seven kits");
            aircraft.player(id).teleportTo(-8.5, 79, -89.5);
        });
        client.waitTicks(7);
        client.getInput().lookAt(STOCK);
        client.waitTicks(6);
        client.getInput().pressKey(o -> o.keyUse);
        client.waitTicks(7);
        check(client.computeOnClient(mc -> mc.player.containerMenu instanceof ChestMenu), "open stock");
        capture("stock");
        client.runOnClient(mc -> {
            var menu = mc.player.containerMenu;
            for (int i = 0; i < 4; i++)
                mc.gameMode.handleContainerInput(menu.containerId, 7 * i, 4 + i, ContainerInput.SWAP, mc.player);
        });
        client.waitTicks(5);
        client.runOnClient(mc -> mc.player.closeContainer());
        client.waitTicks(4);
        server.runOnServer(s -> {
            var inv = aircraft.player(id).getInventory();
            check(inv.getItem(4).is(Items.BOW) && inv.getItem(5).is(Items.IRON_PICKAXE)
                    && inv.getItem(6).is(Items.IRON_SWORD) && inv.countItem(Items.ARROW) == 64, "client took kit");
            var stock = (Container) aircraft.level.getBlockEntity(STOCK);
            for (int i = 0; i < crew.size(); i++) {
                var other = crew.get(i).player().getInventory();
                other.setItem(4, stock.removeItem(15 + i, 1));
                other.setSelectedSlot(4);
            }
            log("survival took bow, iron pickaxe, iron sword and 64 arrows from pad");
            aircraft.player(id).teleportTo(-3, 79, -89.5);
        });
        client.waitTicks(4);
        command("board");
        server.runOnServer(s -> {
            check(aircraft.flight.aboard() == 7, "reboard after stock");
            crew.getFirst().verticalInput(true, false);
        });
        client.waitTicks(70);
        server.runOnServer(s -> {
            crew.getFirst().verticalInput(false, false);
            check(aircraft.flight.airborne(), "pilot takeoff");
        });
    }

    private EndCrystal exposed, caged;
    private int turning;
    private UUID arrowId;
    private boolean shootingThroughRoof;

    private boolean cage(EndCrystal crystal) {
        var center = crystal.blockPosition();
        for (var pos : BlockPos.betweenClosed(center.offset(-2, 0, -2), center.offset(2, 3, 2)))
            if (aircraft.level.getBlockState(pos).is(Blocks.IRON_BARS)) return true;
        return false;
    }

    private void walk(int forward, int left, int ticks) {
        var f = aircraft.flight;
        for (int i = 0; i < ticks; i++) f.walk(id, forward, left, f.yaw(), false,
                (x, y, z) -> aircraft.blocks.containsKey(new BlockPos(x, y, z)));
    }

    private void walkToExtension() {
        // The first free cabin position changes after swapping crew on the island.
        var feet = aircraft.flight.crew().get(id);
        int dz = -1 - (int) feet.z();
        walk(Integer.signum(dz), 0, 5 * Math.abs(dz));
        walk(0, -1, 5 * ((int) feet.x() + 5));
        var end = aircraft.flight.crew().get(id);
        log("walk from " + feet + " to " + end);
        check(end != null && end.x() < -4.5, "stand on oak extension");
    }

    private void flyby() {
        for (int i = 0; i < 50 && server.computeOnServer(s -> aircraft.level.getDragons().isEmpty()); i++)
            client.waitTicks(10);
        var aim = server.computeOnServer(s -> {
            var end = aircraft.level;
            check(end.getDragons().size() == 1 && !end.getDragonFight().hasPreviouslyKilledDragon(), "live vanilla dragon");
            var crystals = new ArrayList<EndCrystal>();
            for (var entity : end.getAllEntities()) if (entity instanceof EndCrystal c) crystals.add(c);
            exposed = crystals.stream().filter(c -> !cage(c)).max(Comparator.comparingDouble(EndCrystal::getY)).orElseThrow();
            caged = crystals.stream().filter(this::cage).max(Comparator.comparingDouble(EndCrystal::getY)).orElseThrow();
            log("vanilla dragon, " + crystals.size() + " crystals, target " + exposed.position() + " caged " + caged.position());
            var f = aircraft.flight;
            f.holdAt(new Flight.Point(exposed.getX() + 15, exposed.getY() + 2, exposed.getZ() - 8));
            walkToExtension();
            // Allow for arrow drop and the deck's motion while releasing the bow.
            return exposed.position().add(0, 1.45, -.4);
        });
        client.getInput().pressKey(o -> o.keyHotbarSlots[4]);
        client.waitTicks(15);
        server.runOnServer(s -> {
            turning = 1;
            log("flyby start " + aircraft.flight.position() + " archer " + aircraft.player(id).position());
            var input = new Input(true, false, false, false, false, false, false);
            crew.getFirst().player().connection.handlePlayerInput(new ServerboundPlayerInputPacket(input));
        });
        look(aim);
        var input = client.getInput();
        input.holdKey(o -> o.keyUse);
        client.waitTicks(20);
        look(aim);
        capture("bow");
        look(aim);
        client.waitTicks(2);
        input.releaseKey(o -> o.keyUse);
        client.waitTicks(13);
        server.runOnServer(s -> {
            turning = 0;
            crew.getFirst().verticalInput(false, false);
            var f = aircraft.flight;
            var p = aircraft.player(id);
            log("flyby end " + f.position() + " yaw=" + f.yaw() + " archer=" + p.position()
                    + " arrows=" + p.getInventory().countItem(Items.ARROW) + " broken=" + exposed.isRemoved());
            check(f.aboard() == 7 && f.position().z() > exposed.getZ() && f.yaw() > 0, "pilot turning past tower");
            check(arrowId != null && p.getInventory().countItem(Items.ARROW) == 63 && exposed.isRemoved(), "arrow broke crystal");
        });
        capture("exposed");
    }

    private void tower() {
        var roof = server.computeOnServer(s -> {
            var f = aircraft.flight;
            walk(0, 1, 15);
            walk(1, 0, 5);
            var center = caged.blockPosition().above(2);
            check(aircraft.level.getBlockState(center).is(Blocks.IRON_BARS), "guarded tower roof");
            crew.getFirst().player().setYRot(0);
            f.align(caged.getX() + 3, caged.getZ(), 0);
            f.holdAt(new Flight.Point(f.position().x(), center.getY() + 13.5, f.position().z()));
            return center;
        });
        client.waitTicks(18);
        server.runOnServer(s -> {
            // Position the line on a roof bar next to the one we will mine.
            var f = aircraft.flight;
            var landing = f.world(-2.99, -12, 0);
            var pos = f.position();
            f.holdAt(new Flight.Point(pos.x() + caged.getX() + 1.45 - landing.x(), pos.y(),
                    pos.z() + caged.getZ() - landing.z()));
            crew.getFirst().command(s, "ladder");
        });
        client.waitTicks(10);
        var input = client.getInput();
        input.pressKey(o -> o.keyHotbarSlots[5]);
        input.lookAt(roof);
        input.holdKey(o -> o.keyShift);
        input.holdKeyFor(o -> o.keyJump, 5);
        client.waitTicks(18);
        server.runOnServer(s -> {
            log("tower foot " + aircraft.ladder.foot() + " hanging " + aircraft.player(id).position() + " " + aircraft.status());
            check(aircraft.climbing(id) && aircraft.flight.aboard() == 6, "descending onto cage");
        });
        input.lookAt(roof);
        capture("rope");
        hangingHud();
        client.waitTicks(43);
        input.releaseKey(o -> o.keyShift);
        client.waitTicks(6);
        server.runOnServer(s -> {
            var p = aircraft.player(id);
            log("roof=" + roof + " player=" + p.position() + " onGround=" + p.onGround());
            check(!aircraft.climbing(id) && aircraft.flight.aboard() == 6 && p.onGround()
                    && Math.abs(p.getY() - roof.getY() - 1) < .1, "landed on cage");
        });
        check(hud.isEmpty(), "cleared after reaching roof " + hud);
        input.lookAt(roof);
        client.waitTicks(6);
        capture("bars");
        input.holdKeyFor(o -> o.keyAttack, 31);
        client.waitTicks(4);
        server.runOnServer(s -> {
            var pick = aircraft.player(id).getMainHandItem();
            log("mined " + aircraft.level.getBlockState(roof) + " with " + pick + " damage " + pick.getDamageValue());
            check(aircraft.level.getBlockState(roof).isAir() && pick.is(Items.IRON_PICKAXE)
                    && pick.getDamageValue() > 0 && caged.isAlive(), "pick opened cage");
        });
        capture("opening");
        input.holdKeyFor(o -> o.keyJump, 72);
        client.waitTicks(5);
        server.runOnServer(s -> {
            var f = aircraft.flight;
            log("back on deck " + aircraft.player(id).position() + " " + aircraft.status());
            check(f.aboard() == 7 && !aircraft.climbing(id), "return from roof");
            // Aim through the hole from the top of the ladder, clear of the blast.
            var anchor = f.world(-3.37, -2, 0);
            var pos = f.position();
            f.holdAt(new Flight.Point(pos.x() + caged.getX() - anchor.x(), pos.y(), pos.z() + caged.getZ() - anchor.z()));
            crew.getFirst().command(s, "haul");
            crew.getFirst().command(s, "ladder");
        });
        input.pressKey(o -> o.keyHotbarSlots[4]);
        client.waitTicks(10);
        input.holdKey(o -> o.keyShift);
        input.holdKeyFor(o -> o.keyJump, 5);
        input.releaseKey(o -> o.keyShift);
        client.waitTicks(8);
        input.lookAt(roof);
        input.holdKey(o -> o.keyUse);
        client.waitTicks(22);
        capture("through");
        server.runOnServer(s -> {
            shootingThroughRoof = true;
            arrowId = null;
        });
        input.releaseKey(o -> o.keyUse);
        client.waitTicks(12);
        server.runOnServer(s -> {
            var p = aircraft.player(id);
            log("shot from " + p.position() + " health=" + p.getHealth() + " arrows=" + p.getInventory().countItem(Items.ARROW)
                    + " caged crystal broken=" + caged.isRemoved());
            shootingThroughRoof = false;
            check(arrowId != null && caged.isRemoved() && p.getInventory().countItem(Items.ARROW) == 62 && aircraft.climbing(id),
                    "shoot through mined bar");
        });
        capture("caged");
        input.holdKeyFor(o -> o.keyJump, 18);
        client.waitTicks(4);
        server.runOnServer(s -> {
            check(aircraft.flight.aboard() == 7, "back aboard after second crystal");
            crew.getFirst().command(s, "haul");
        });
    }

    private int surface(int x, int z) {
        return aircraft.level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
    }

    // Find a flat patch on this seed. Do not place a pad or remove any terrain.
    private Flight.Point landing() {
        for (int x = 28; x >= 13; x--) for (int z = -x/3; z <= x/3; z++) {
            int y = surface(x, z);
            boolean flat = true;
            for (int dx = -5; dx <= 2; dx++) for (int dz = -3; dz <= 4; dz++) {
                int h = surface(x + dx, z + dz);
                if (h > y || (Math.abs(dx) == 2 && Math.abs(dz) == 2 && h != y)) flat = false;
            }
            if (flat) return new Flight.Point(x + .5, y + 4, z + .5);
        }
        throw new AssertionError("no landing spot east of podium");
    }

    private EnderDragon dragon;
    private int ground;
    private Flight.Point door;

    private void land() {
        server.runOnServer(s -> {
            var f = aircraft.flight;
            var hovering = landing();
            log("landing approach " + hovering);
            f.holdAt(hovering);
            crew.getFirst().verticalInput(false, true);
        });
        client.waitTicks(22);
        server.runOnServer(s -> {
            crew.getFirst().verticalInput(false, false);
            var f = aircraft.flight;
            log("landed " + f.position() + " " + aircraft.status());
            check(f.landed() && f.aboard() == 7 && aircraft.supported(f.position()), "pilot landed on island");
            door = f.world(-3.5, 0, 0);
            ground = surface(0, -9);
        });
        command("leave");
        client.getInput().pressKey(o -> o.keyHotbarSlots[6]);
        look(new Vec3(.5, ground + 2, .5));
        client.waitTicks(8);
        capture("ground");
        server.runOnServer(s -> {
            var p = aircraft.player(id);
            check(p.onGround() && aircraft.flight.aboard() == 6 && p.getMainHandItem().is(Items.IRON_SWORD),
                    "survival player on island");
            log("left aircraft at " + p.position() + " sword=" + p.getMainHandItem());
            // Skip the other towers; let the original dragon fight resolve every sword hit.
            var skipped = new ArrayList<EndCrystal>();
            for (var entity : aircraft.level.getAllEntities()) if (entity instanceof EndCrystal c) skipped.add(c);
            skipped.forEach(EndCrystal::discard);
            log("fixture: remaining crystals removed=" + skipped.size());
            dragon = aircraft.level.getDragons().getFirst();
            dragon.snapTo(.5, ground + 2, .5, 0, 0);
            dragon.setDeltaMovement(Vec3.ZERO);
            dragon.yRotA = 0;
            dragon.getPhaseManager().setPhase(EnderDragonPhase.SITTING_ATTACKING);
            dragon.setHealth(40);
            log("staged vanilla dragon at " + dragon.position() + " hp=" + dragon.getHealth());
        });
        client.waitTicks(14);
        capture("perch");
    }

    private void melee() {
        server.runOnServer(s -> aircraft.player(id).teleportTo(.5, ground, -8.65));
        client.waitTicks(6);
        int dragonId = server.computeOnServer(s -> dragon.getId());
        var target = client.computeOnClient(mc -> ((EnderDragon) mc.level.getEntity(dragonId)).head.getBoundingBox().getCenter());
        look(target);
        client.waitTicks(3);
        capture("sword");
        client.runOnClient(mc -> log("client eye=" + mc.player.getEyePosition() + " target=" + target +
                " hit=" + mc.hitResult.getType() + " " + mc.hitResult.getLocation()));
        check(client.computeOnClient(mc -> mc.hitResult instanceof EntityHitResult hit
                && hit.getEntity() instanceof EnderDragonPart), "client crosshair on dragon");
        client.getInput().pressKey(o -> o.keyAttack);
        client.waitTicks(4);
        server.runOnServer(s -> {
            log("client sword hp 40 -> " + dragon.getHealth() + " source=" + dragon.getLastDamageSource());
            check(dragon.getHealth() < 40 && dragon.getLastDamageSource().getEntity() == aircraft.player(id),
                    "client sword damaged dragon");
        });
        capture("first-hit");
        server.runOnServer(s -> aircraft.player(id).teleportTo(door.x(), door.y(), door.z()));
        client.waitTicks(6);
        look(new Vec3(.5, ground + 2, .5));
        for (int i = 0; i < crew.size(); i++) {
            var mate = crew.get(i);
            var role = i == 0 ? "pilot" : i == 1 ? "copilot" : "board";
            server.runOnServer(s -> {
                mate.command(s, "leave");
                mate.player().teleportTo(.5, ground, -8.65);
                mate.player().setYRot(0);
            });
            client.waitTicks(3);
            server.runOnServer(s -> {
                var p = mate.player();
                var head = dragon.head;
                float before = dragon.getHealth();
                log(p.getName().getString() + " at " + p.position() + " target " + head.getBoundingBox()
                        + " ready=" + p.getAttackStrengthScale(0));
                check(p.getMainHandItem().is(Items.IRON_SWORD) && p.isWithinAttackRange(p.getMainHandItem(),
                        head.getBoundingBox(), 0), "melee reach");
                p.connection.handleAttack(new ServerboundAttackPacket(head.getId()));
                float after = dragon.getHealth();
                log(p.getName().getString() + " hp " + before + " -> " + after);
                check(after < before && (after == 0) == (mate == crew.getLast()) && dragon.getLastDamageSource().getEntity() == p,
                        "crew sword damaged dragon");
                p.teleportTo(door.x(), door.y(), door.z());
                mate.command(s, role);
                check(aircraft.flight.aboard() == 6, "return to post");
            });
            if (mate != crew.getLast()) client.waitTicks(11);
        }
        capture("last-hit");
    }

    private void victory() {
        server.runOnServer(s -> aircraft.player(id).teleportTo(door.x(), door.y(), door.z()));
        client.waitTicks(4);
        command("board");
        server.runOnServer(s -> {
            walkToExtension();
            check(aircraft.flight.aboard() == 7 && aircraft.blocks.equals(built)
                    && aircraft.cargo.get(BARREL).countItem(Items.COAL) == 11 && BlackEscape.current() == aircraft,
                    "same aircraft, cargo, platform and all seven after battle");
            crew.getFirst().player().setYRot(0);
            crew.getFirst().verticalInput(true, false);
        });
        client.waitTicks(80);
        look(new Vec3(.5, ground + 11, .5));
        capture("death");
        client.waitTicks(24);
        server.runOnServer(s -> {
            crew.getFirst().verticalInput(false, false);
            check(aircraft.flight.airborne(), "climb above podium");
        });
        for (int i = 0; i < 23 && !hud.contains("中央返回门"); i++) client.waitTicks(10);
        server.runOnServer(s -> {
            int portals = 0;
            for (var pos : BlockPos.betweenClosed(-3, ground - 6, -3, 3, ground + 6, 3))
                if (aircraft.level.getBlockState(pos).is(Blocks.END_PORTAL)) portals++;
            log("dragon removed=" + dragon.isRemoved() + " central portal blocks=" + portals + " " + aircraft.status());
            check(dragon.isRemoved() && aircraft.level.getDragonFight().hasPreviouslyKilledDragon()
                    && portals > 0, "vanilla End exit");
        });
        check(hud.contains("→ 中央返回门") && hud.contains("7/7"), hud);
        look(new Vec3(.5, ground, .5));
        client.waitTicks(8);
        capture("return");
    }

    private void look(Vec3 target) {
        client.runOnClient(mc -> {
            var d = target.subtract(mc.player.getEyePosition());
            mc.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
            mc.player.setXRot((float) Math.toDegrees(Math.atan2(-d.y, Math.hypot(d.x, d.z))));
        });
    }

    private void observe(MinecraftServer s) {
        crew.forEach(ScriptCrew::tickConnection);
        if (crew.isEmpty()) return;
        if (turning > 0) {
            if (turning == 17) crew.getFirst().verticalInput(false, false);
            crew.getFirst().player().setYRot(Math.min(30, turning++ - 18));
        } else if (!shootingThroughRoof) return;
        for (var entity : aircraft.level.getAllEntities()) {
            if (entity instanceof Arrow arrow && arrow.getOwner() == aircraft.player(id)) {
                arrowId = arrow.getUUID();
                log("arrow " + arrowId + " at " + arrow.position() + " yaw=" + aircraft.flight.yaw());
            }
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

    private static void log(String msg) { System.out.println("[dragon21] " + msg); }
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
