package dev.beijong.mcblack;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.joml.Quaternionf;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** One server session, one airframe. All input, seating, world changes and HUD updates run on the server thread. */
public final class Sortie implements Flight.Airspace {
    ServerLevel level;
    final Flight flight;
    final Deck deck = new Deck(this);
    final Pursuit pursuit = new Pursuit();
    final GatePassage gates = new GatePassage();
    final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    final RopeLadder ladder;
    private final Recovery recovery = new Recovery(this);
    final Rescue rescue;
    private final Assembly assembly = new Assembly();
    private final Helipad.Start start;
    final Map<BlockPos, SimpleContainer> cargo = assembly.cargo;
    private final Set<UUID> welcomed = new HashSet<>();
    private final Map<BlockPos, FlightPiece> projections = new HashMap<>();
    private final Map<UUID, FlightPiece> seats = new HashMap<>();
    private static final BlockPos LAMP = new BlockPos(-2, 1, 3);
    private double rotorAngle;
    private int ticks;

    Sortie(ServerLevel level, Helipad.Start start) {
        this.level = level;
        this.start = start;
        flight = new Flight(start.parts());
        ladder = new RopeLadder(flight, (x, y, z) -> blocks.containsKey(new BlockPos(x, y, z)));
        rescue = new Rescue(this);
        Helipad.build(level, assembly.placed, start);
        Supplies.build(level);
    }

    void welcome(ServerPlayer player) {
        if (welcomed.size() < 7 && !player.isSpectator() && welcomed.add(player.getUUID())) {
            Helipad.welcome(level.getServer().overworld(), player, welcomed.size() - 1, start);
        }
    }

    // Ask vanilla to replace the dead player only after normal death drops and world ticking.
    private void respawnCrew() {
        var players = level.getServer().getPlayerList();
        for (var id : welcomed) {
            var player = players.getPlayer(id);
            if (player != null && player.getHealth() <= 0 && !player.isSpectator()) {
                player.getInventory().dropAll(); // also drop anything retained by keepInventory
                player.connection.handleClientCommand(new ServerboundClientCommandPacket(
                        ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
            }
        }
    }

    void rejoin(ServerPlayer player) {
        var id = player.getUUID();
        if (!welcomed.contains(id) || player.isSpectator()) return;
        remove(id);
        pursuit.revive(id);
        boolean aboard = !blocks.isEmpty() && flight.board(id, Flight.Role.CABIN);
        var feet = aboard ? flight.passenger(id) : flight.world(1, 0, 0);
        player.teleportTo(level, feet.x(), feet.y(), feet.z(), Set.of(), (float) flight.yaw(), 0, true);
        if (aboard) DeckSync.stand(player, feet, deck);
    }

    public Flight flight() { return flight; }
    boolean crewMember(UUID id) { return welcomed.contains(id); }
    public boolean climbing(UUID id) { return ladder.holding(id); }

    void placed(ServerPlayer player, BlockPos pos) {
        if (blocks.isEmpty() && player.level() == level) assembly.placed(pos);
    }

    boolean isController(ServerPlayer player, BlockPos pos) {
        return blocks.isEmpty() && player.level() == level && pos.equals(assembly.controller());
    }

    private boolean nearby(ServerPlayer player) {
        return player.level() == level && player.isAlive() && !player.isSpectator()
                && flight.canBoard(new Flight.Point(player.getX(), player.getY(), player.getZ()));
    }

    String assemble(ServerPlayer player) {
        if (!blocks.isEmpty()) return "已装配。/black pilot、copilot 或 board 登机。";
        if (!nearby(player)) return "请到机身旁装配。";
        String result = assembly.assemble(level, blocks);
        if (!blocks.isEmpty()) {
            flight.trimFirstAssembly(blocks.keySet());
            render();
        }
        return result;
    }

    String disassemble(ServerPlayer player) {
        if (blocks.isEmpty()) return "机体已在地面。";
        if (!flight.landed() || !nearby(player)) return "请先落稳，在机旁拆解。";
        if (flight.aboard() > 0) return "请全员 /black leave 离机后拆解。";
        if (!ladder.hangers().isEmpty()) return "梯上还有人，暂不能拆解。";
        if (!assembly.restore(level, flight, blocks)) return "还原区域有障碍，请换一片空地。";
        ladder.haul();
        clearProjections();
        return "机体已还原，可继续拆改。";
    }

    String board(ServerPlayer player, Flight.Role role) {
        if (!crewMember(player.getUUID())) return "本局仅限登记的七名队员登机。";
        if (blocks.isEmpty()) return "请先用 /black assemble 装配直升机。";
        UUID id = player.getUUID();
        if (climbing(id)) return "请先沿梯爬回甲板。";
        if (!flight.crew().containsKey(id) && !nearby(player)) return "请在地面走到直升机旁登机。";
        if (!flight.board(id, role)) return "席位已有人，请先协调换岗。";
        if (role == Flight.Role.CABIN) {
            unseat(id);
            var feet = flight.passenger(id);
            player.teleportTo(feet.x(), feet.y(), feet.z());
            DeckSync.stand(player, feet, deck);
        } else if (!seat(player)) {
            remove(id);
            return "未能登机，请在机旁重试。";
        }
        return switch (role) {
            case PILOT -> "空格启动或上升，Shift 中止或下降。WASD 平移，转头转向，松开悬停。/black board 交班。";
            case COPILOT -> "副驾用 /black lamp 开关探照灯，转头瞄准，开灯油耗 +30%。/black board 换岗。";
            case CABIN -> "已入舱。WASD 走动，Shift 防失足。/black pilot 接手，/black leave 离机。";
        };
    }

    String lamp(ServerPlayer player) {
        var id = player.getUUID();
        if (!id.equals(flight.copilot()) || player.level() != level || !player.isAlive()
                || player.isSpectator() || player.getVehicle() != seats.get(id))
            return "请先坐上副驾，再操作探照灯。";
        if (!blocks.containsKey(LAMP) || !blocks.get(LAMP).is(Blocks.REDSTONE_LAMP))
            return "探照灯缺失。请在副驾前柱装回红石灯。";
        if (!flight.lampOn() && (blocks.containsKey(LAMP.west()) || blocks.containsKey(LAMP.west().north())
                || blocks.containsKey(LAMP.west().north().below())))
            return "右舷有方块挡住灯或探身位置。";
        if (!flight.lamp(id, !flight.lampOn())) return "请先加油。";
        return flight.lampOn() ? "探照灯开启，油耗 +30%。朝右下方转头扫灯。" : "探照灯关闭。";
    }

    BlackTide.Beam beam() {
        var copilot = player(flight.copilot());
        if (copilot == null || !flight.lampOn()) return null;
        var aim = copilot.getLookAngle();
        return flight.beam(aim.x, aim.y, aim.z);
    }

    private boolean seat(ServerPlayer player) {
        UUID id = player.getUUID();
        FlightPiece anchor = seats.get(id);
        Flight.Point feet = flight.passenger(id);
        if (anchor == null || anchor.isRemoved()) {
            DeckSync.send(player, null);
            if (!player.isChangingDimension())
                player.teleportTo(level, feet.x(), feet.y(), feet.z(), Set.of(), (float) flight.yaw(), 0, true);
            anchor = new FlightPiece(level);
            anchor.carry(player, feet);
            if (!level.addFreshEntity(anchor)) return false;
            seats.put(id, anchor);
        }
        if (player.getVehicle() != anchor && !player.startRiding(anchor, true, false)) return false;
        anchor.carry(player, feet);
        return true;
    }

    void remove(UUID id) {
        if (flight.crew().containsKey(id) || climbing(id)) {
            var departing = player(id);
            if (departing != null) departing.sendOverlayMessage(Component.literal(""));
        }
        ladder.release(id);
        flight.remove(id);
        DeckSync.send(player(id), null);
        unseat(id);
    }

    private void unseat(UUID id) {
        FlightPiece seat = seats.remove(id);
        if (seat != null) {
            seat.ejectPassengers();
            seat.discard();
        }
    }

    /** GateRoute already moved the origin. Keep local positions, blocks and inventories in place. */
    boolean transfer(ServerLevel destination, Flight.Point previous) {
        var passengers = flight.crew().keySet().stream().map(this::player).toList();
        if (passengers.size() != 7 || !flight.crew().keySet().equals(welcomed)
                || passengers.stream().anyMatch(p -> p == null || !p.isAlive()
                || p.isSpectator() || !flight.walking(p.getUUID())
                && (!p.isPassenger() || p.getVehicle() != seats.get(p.getUUID())))) {
            flight.holdAt(previous);
            return false;
        }
        for (var passenger : passengers) {
            if (passenger.containerMenu != passenger.inventoryMenu) passenger.closeContainer();
            DeckSync.send(passenger, null);
            unseat(passenger.getUUID());
        }
        clearProjections();
        for (var passenger : passengers) {
            if (!movePassenger(passenger, destination)) {
                flight.holdAt(previous);
                for (var moved : passengers) {
                    if (moved.level() != level) movePassenger(moved, level);
                }
                return false;
            }
        }
        level = destination;
        return true;
    }

    private boolean movePassenger(ServerPlayer passenger, ServerLevel destination) {
        var p = flight.passenger(passenger.getUUID());
        return passenger.teleportTo(destination, p.x(), p.y(), p.z(), Set.of(),
                passenger.getYRot(), passenger.getXRot(), true);
    }

    String leave(ServerPlayer player) {
        if (climbing(player.getUUID())) {
            remove(player.getUUID());
            player.teleportTo(player.getX(), player.getY(), player.getZ());
            return "已松手。";
        }
        if (!flight.crew().containsKey(player.getUUID())) return "你已在机外。";
        remove(player.getUUID());
        updateHud();
        var exit = flight.world(-3.5, 0, 0);
        player.teleportTo(exit.x(), exit.y(), exit.z());
        return "已从右舱门离机。";
    }

    ServerPlayer player(UUID id) {
        return id != null && level.getPlayerByUUID(id) instanceof ServerPlayer p ? p : null;
    }

    private void updateHud() {
        var text = Component.literal(status());
        // Climbers still need the current count, but are not aboard for gate checks.
        var viewers = new HashSet<>(flight.crew().keySet());
        viewers.addAll(ladder.hangers());
        for (UUID id : viewers) {
            var passenger = player(id);
            if (passenger != null) passenger.sendOverlayMessage(text);
        }
    }

    String status() {
        if (blocks.isEmpty()) return "待装配。空手右键磁石或 /black assemble。";
        String phase = flight.fuelHeat() == 0 ? (flight.airborne() ? "下沉" : "停机")
                : flight.landed() ? "怠速" : flight.airborne() ? "飞行" : "起飞";
        String lamp = flight.lampOn() ? " §e灯+30%" : "";
        String warning = flight.lampOn() ? pursuit.warning(level, beam()) : "";
        if (level.dimension() == Level.END) {
            var fight = level.getDragonFight();
            return EndStage.hud(flight, phase, fight != null && fight.hasPreviouslyKilledDragon()) + lamp + warning;
        }
        boolean nether = level.dimension() == Level.NETHER;
        String route = nether ? GateRoute.END.hud(flight, phase + " 珠" + gates.pearls() + "/3")
                : GateRoute.NETHER.hud(flight, phase);
        if (!warning.isEmpty()) return route + lamp + warning;
        return route + lamp + (nether ? Supplies.netherMarkers(flight) : Supplies.markers(flight));
    }

    void tick() {
        gates.prepare(level, flight.position());
        if (blocks.isEmpty()) {
            pursuit.tick(this, null);
            respawnCrew();
            return;
        }
        for (UUID id : List.copyOf(flight.crew().keySet())) {
            var player = player(id);
            if (player == null || !player.isAlive() || player.isSpectator()) remove(id);
        }
        if (!flight.airborne()) {
            for (var player : level.players()) {
                if (!crewMember(player.getUUID()) || player.isPassenger() || climbing(player.getUUID()) || !nearby(player)) continue;
                Input keys = player.getLastClientInput();
                flight.enterDoor(player.getUUID(), new Flight.Point(player.getX(), player.getY(), player.getZ()),
                        player.getYRot(), axis(keys.forward(), keys.backward()), axis(keys.left(), keys.right()),
                        (x, y, z) -> blocks.containsKey(new BlockPos(x, y, z)));
            }
        }
        var pilot = player(flight.pilot());
        Input input = pilot == null ? Input.EMPTY : pilot.getLastClientInput();
        var controls = new Flight.Controls(axis(input.forward(), input.backward()), axis(input.left(), input.right()),
                input.jump(), input.shift(), pilot == null ? flight.yaw() : pilot.getYRot());
        var previous = flight.position();
        flight.tick(flight.pilot(), controls, this);
        for (UUID id : List.copyOf(flight.crew().keySet())) {
            if (flight.walking(id)) walk(player(id));
        }
        flight.balance(blocks.keySet(), this);
        rescue.tick();
        gates.tick(this, previous, controls.forward() > 0);
        render();
        for (UUID id : List.copyOf(flight.crew().keySet())) {
            ServerPlayer passenger = player(id);
            if (passenger == null) remove(id);
            else if (flight.walking(id)) DeckSync.stand(passenger, flight.passenger(id), deck);
            else if (!seat(passenger)) remove(id);
        }
        pursuit.tick(this, beam());
        respawnCrew();
        if (ticks++ % 5 == 0 || flight.signal()) updateHud();
        sound();
        recovery.tick(welcomed);
    }

    private void walk(ServerPlayer passenger) {
        UUID id = passenger.getUUID();
        Input keys = passenger.getLastClientInput();
        var local = flight.walk(id, axis(keys.forward(), keys.backward()), axis(keys.left(), keys.right()),
                passenger.getYRot(), keys.shift(), (x, y, z) -> blocks.containsKey(new BlockPos(x, y, z)));
        if (!flight.walking(id)) {
            var feet = flight.world(local.x(), local.y(), local.z());
            DeckSync.send(passenger, null);
            passenger.teleportTo(feet.x(), feet.y(), feet.z());
        }
    }

    private static int axis(boolean positive, boolean negative) {
        return (positive ? 1 : 0) - (negative ? 1 : 0);
    }

    private void sound() {
        var p = flight.position();
        if (flight.lowFuelSignal()) {
            level.playSound(null, p.x(), p.y(), p.z(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 2, 1.6f);
            for (UUID id : flight.crew().keySet())
                player(id).sendSystemMessage(Component.literal("§c余油 20%！手持燃料输入 /black fuel。"));
        }
        if (flight.signal()) {
            level.playSound(null, p.x(), p.y(), p.z(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 2, 1.4f);
            for (var player : level.players()) {
                if (player.distanceToSqr(p.x(), p.y(), p.z()) <= 48 * 48)
                    player.sendSystemMessage(Component.literal("起飞信号！三秒后离地，驾驶员按 Shift 中止。"));
            }
        }
        float speed = (float) flight.rotor();
        if (speed > 0 && ticks % Math.max(3, Math.round(13 - 10 * speed)) == 0) {
            level.playSound(null, p.x(), p.y() + 4, p.z(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS,
                    0.15f + 0.55f * speed, 0.65f + speed);
        }
    }

    private void render() {
        rotorAngle = (rotorAngle + flight.rotor() * 18) % 360;
        var body = new Quaternionf(flight.rotation());
        var rotor = new Quaternionf(body).rotateY((float) Math.toRadians(-rotorAngle));
        for (var part : blocks.entrySet()) {
            BlockPos offset = part.getKey();
            FlightPiece piece = projections.get(offset);
            boolean spawn = piece == null || piece.isRemoved();
            if (spawn) {
                piece = new FlightPiece(level);
                piece.block(part.getValue());
            }
            if (offset.equals(LAMP) && part.getValue().is(Blocks.REDSTONE_LAMP))
                piece.block(part.getValue().setValue(BlockStateProperties.LIT, flight.lampOn()));
            piece.show(flight.position(), offset, offset.getY() == 4 ? rotor : body);
            if (spawn && level.addFreshEntity(piece)) projections.put(offset, piece);
        }
    }

    void detach(BlockPos part) {
        if (part.equals(LAMP) && flight.lampOn()) flight.lamp(flight.copilot(), false);
        blocks.remove(part);
        var piece = projections.remove(part);
        if (piece != null) piece.discard();
    }

    void clearProjections() {
        rescue.clear();
        projections.values().forEach(FlightPiece::discard);
        projections.clear();
    }

    void close() {
        ladder.hangers().forEach(this::remove);
        gates.close();
        pursuit.reset();
        List.copyOf(seats.keySet()).forEach(this::remove);
        clearProjections();
    }

    @Override
    public boolean clear(Flight.Point p) {
        var hull = new Clearance(p, flight.rotation(), blocks.keySet());
        if (hull.bounds.minY < level.getMinY() || hull.bounds.maxY > level.getMaxY() + 1
                || !level.getWorldBorder().isWithinBounds(hull.bounds)) return false;
        for (var shape : level.getBlockCollisions(null, hull.bounds)) {
            for (var box : shape.toAabbs()) if (hull.hits(box)) return false;
        }
        return true;
    }

    @Override
    public boolean supported(Flight.Point p) {
        for (int x : new int[]{-2, 2}) for (int z : new int[]{-2, 2}) {
            var corner = flight.world(x, 0, z);
            BlockPos below = BlockPos.containing(corner.x(), p.y() - 2, corner.z());
            if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) return false;
        }
        return true;
    }
}
