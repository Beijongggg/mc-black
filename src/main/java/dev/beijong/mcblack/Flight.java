package dev.beijong.mcblack;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Set;
import net.minecraft.core.BlockPos;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** One airframe. Crew positions stay in deck space during flight. */
public final class Flight {
    public record Point(double x, double y, double z) {}
    public enum Role { PILOT, COPILOT, CABIN }

    private static final List<Point> CABIN = List.of(
        new Point(1, 0, 0), new Point(-1, 0, 0), new Point(0, 0, -1),
        new Point(1, 0, -2), new Point(-1, 0, -2), new Point(0, 0, 1), new Point(0, 0, -2)
    );
    public static final Point PILOT_SEAT = new Point(1, 0, 2), COPILOT_SEAT = new Point(-2, 0, 2);

    static List<Point> seats() {
        var seats = new java.util.ArrayList<>(CABIN);
        seats.add(PILOT_SEAT);
        seats.add(COPILOT_SEAT);
        return seats;
    }

    void align(double x, double z, double degrees) {
        position = new Point(x, position.y, z);
        yaw = degrees;
    }

    private final Map<UUID, Point> crew = new LinkedHashMap<>();
    private Point position = new Point(0.5, 160, 0.5);
    private UUID pilot, copilot;
    private boolean lampOn;

    public boolean lampOn() { return lampOn; }

    public BlackTide.Beam beam(double dx, double dy, double dz) {
        if (!lampOn) return null;
        var lens = world(-2.51, 1.5, 3);
        return new BlackTide.Beam(lens.x, lens.y, lens.z, dx, dy, dz);
    }

    public boolean lamp(UUID id, boolean on) {
        if (copilot == null || !copilot.equals(id) || on && heat == 0) return false;
        lampOn = on;
        crew.put(id, on ? new Point(BlackTide.Beam.LEAN_X, COPILOT_SEAT.y, COPILOT_SEAT.z) : COPILOT_SEAT);
        return true;
    }

    void relocate(Point exit) { position = exit; }

    void holdAt(Point before) {
        position = before;
        vx = vz = 0;
    }

    public Point position() { return position; }
    public UUID pilot() { return pilot; }
    public UUID copilot() { return copilot; }
    public Map<UUID, Point> crew() { return Collections.unmodifiableMap(crew); }
    public int aboard() { return crew.size(); }

    // Forty units per flight tick keep both the 1/4 idle rate and lamp surcharge exact.
    private static final int SECOND = 20 * 40, CAPACITY = 300 * SECOND;
    private int heat = 120 * SECOND;
    private boolean alarm;

    public boolean lowFuelSignal() { return alarm; }

    public int fuelHeat() { return heat; }
    public int fuelPercent() { return Math.ceilDiv(heat * 100, CAPACITY); }

    /** After the whole crew has retreated to the landing pad. */
    public void restart(int seconds) {
        if (lampOn) lamp(copilot, false);
        spool = coasting = 0;
        vx = vz = 0;
        heat = Math.clamp(seconds, 0, CAPACITY / SECOND) * SECOND;
        alarm = false;
    }

    /** Pay for spin-up, level cruise, approach and two seconds of braking. */
    public void recover(Point entry, BlockPos supply, Airspace sky) {
        position = entry;
        yaw = roll = pitch = 0;
        double distance = Math.hypot(supply.getX() + .5 - entry.x, supply.getZ() + .5 - entry.z);
        double descent = Math.abs(supply.getY() + 2 - entry.y);
        restart(5 + (int) Math.ceil(distance / 13 + descent / 5));
        if (!sky.supported(entry)) spool = SPOOL_TICKS;
    }

    public boolean stranded(boolean inFog, boolean usableFuel) {
        return heat == 0 && inFog && !usableFuel;
    }

    public boolean refuel(int burnTicks) {
        if (burnTicks <= 0 || heat == CAPACITY) return false;
        heat = (int) Math.min(CAPACITY, heat + burnTicks * 10L);
        return true;
    }

    public boolean board(UUID id, Role role) {
        if (aboard() >= 7 && !crew.containsKey(id)) return false;
        if (role == Role.PILOT && pilot != null && !pilot.equals(id)) return false;
        if (role == Role.COPILOT && copilot != null && !copilot.equals(id)) return false;
        remove(id);
        crew.put(id, switch (role) {
            case PILOT -> {
                pilot = id;
                yield PILOT_SEAT;
            }
            case COPILOT -> {
                copilot = id;
                yield COPILOT_SEAT;
            }
            case CABIN -> CABIN.stream().filter(p -> !crew.containsValue(p)).findFirst().orElseThrow();
        });
        return true;
    }

    boolean stepAboard(UUID id, int x, Deck deck) {
        if (aboard() >= 7 || crew.containsKey(id)) return false;
        for (int z : new int[]{0, 1, -1}) {
            var landing = new Point(x, 0, z);
            if (crew.containsValue(landing) || !canStand(landing, deck, true)) continue;
            crew.put(id, landing);
            return true;
        }
        return false;
    }

    public boolean walking(UUID id) {
        return crew.containsKey(id) && !id.equals(pilot) && !id.equals(copilot);
    }

    public interface Deck {
        boolean occupied(int x, int y, int z);
    }

    /** Walk relative to the deck. A free edge only catches crouching players. */
    public Point walk(UUID id, double forward, double left, double facing, boolean crouch, Deck deck) {
        Point feet = crew.get(id);
        if (!walking(id)) return feet;
        double angle = Math.toRadians(facing - yaw);
        double speed = (crouch ? .065 : .20) / Math.max(1, Math.hypot(forward, left));
        double dx = speed * (left * Math.cos(angle) - forward * Math.sin(angle));
        double dz = speed * (left * Math.sin(angle) + forward * Math.cos(angle));
        var x = new Point(feet.x + dx, feet.y, feet.z);
        if (canStand(x, deck, crouch)) feet = x;
        var z = new Point(feet.x, feet.y, feet.z + dz);
        if (canStand(z, deck, crouch)) feet = z;
        if (supported(feet, deck)) crew.put(id, feet);
        else remove(id);
        return feet;
    }

    private static int cell(double v) { return (int) Math.floor(v + .5); }

    private static boolean supported(Point feet, Deck deck) {
        for (double x : new double[]{-.27, .27}) for (double z : new double[]{-.27, .27}) {
            if (deck.occupied(cell(feet.x + x), (int) feet.y - 1, cell(feet.z + z))) return true;
        }
        return false;
    }

    private static boolean canStand(Point feet, Deck deck, boolean crouch) {
        if (crouch && !supported(feet, deck)) return false;
        for (double x : new double[]{-.29, .29}) for (double z : new double[]{-.29, .29}) {
            int bx = cell(feet.x + x), bz = cell(feet.z + z), by = (int) feet.y;
            if (deck.occupied(bx, by, bz) || deck.occupied(bx, by + 1, bz)) return false;
        }
        return true;
    }

    public void remove(UUID id) {
        crew.remove(id);
        if (id.equals(pilot)) pilot = null;
        if (id.equals(copilot)) {
            copilot = null;
            lampOn = false;
        }
    }

    public Point passenger(UUID id) {
        Point p = crew.get(id);
        return world(p.x, p.y, p.z);
    }

    private final int trimX;
    private int trimZ;
    private boolean needsTailTrim;
    private double roll, pitch;

    public Flight() { this(Airframe.parts()); }

    Flight(List<Airframe.Part> starter) {
        trimX = starter.stream().mapToInt(Airframe.Part::x).sum();
        trimZ = starter.stream().mapToInt(Airframe.Part::z).sum();
        needsTailTrim = starter.isEmpty();
    }

    // On an empty pad the first airframe sets the tail trim. Keep side loads and later edits live.
    void trimFirstAssembly(Set<BlockPos> blocks) {
        if (!needsTailTrim || blocks.isEmpty()) return;
        trimZ = blocks.stream().mapToInt(BlockPos::getZ).sum();
        needsTailTrim = false;
    }

    public void balance(Set<BlockPos> blocks, Airspace sky) {
        if (!airborne()) {
            roll = pitch = 0;
            return;
        }
        double x = -trimX, z = -trimZ;
        for (var part : blocks) {
            x += part.getX();
            z += part.getZ();
        }
        for (var passenger : crew.values()) {
            x += 2.5 * passenger.x;
            z += 2.5 * passenger.z;
        }
        double oldRoll = roll, oldPitch = pitch;
        roll = approach(roll, Math.clamp(-x * .38, -8, 8), .5);
        pitch = approach(pitch, Math.clamp(z * .28, -6, 6), .5);
        if ((roll != oldRoll || pitch != oldPitch) && !sky.clear(position)) {
            roll = oldRoll;
            pitch = oldPitch;
        }
    }

    Quaterniond rotation() {
        return new Quaterniond().rotationY(Math.toRadians(-yaw))
                .rotateZ(Math.toRadians(roll)).rotateX(Math.toRadians(pitch));
    }

    public Point world(double x, double y, double z) {
        var v = rotation().transform(new Vector3d(x, y, z));
        return new Point(position.x + v.x, position.y + v.y, position.z + v.z);
    }

    public Point local(double x, double y, double z) {
        var v = rotation().transformInverse(new Vector3d(x - position.x, y - position.y, z - position.z));
        return new Point(v.x, v.y, v.z);
    }

    public boolean canBoard(Point p) {
        Point delta = local(p.x, p.y, p.z);
        return !airborne() && Math.abs(delta.y) <= 2 && Math.hypot(delta.x, delta.z) <= 6;
    }

    /** The physical apron is one block below deck. Only an inward step crosses the sill. */
    public boolean enterDoor(UUID id, Point feet, double facing, double forward, double left, Deck deck) {
        if (airborne() || crew.containsKey(id) || aboard() >= 7) return false;
        Point local = local(feet.x, feet.y, feet.z);
        double side = Math.signum(local.x), angle = Math.toRadians(facing - yaw);
        if (Math.abs(Math.abs(local.x) - 2.5) > .45 || Math.abs(local.z) > 1.15
                || local.y < -1.1 || local.y > .3
                || side * (left * Math.cos(angle) - forward * Math.sin(angle)) >= -.25) return false;
        var doorway = new Point(side * 2, 0, local.z);
        if (!canStand(doorway, deck, true)) return false;
        crew.put(id, doorway);
        return true;
    }

    public double yaw() { return yaw; }

    private static double wrap(double degrees) {
        return Math.IEEEremainder(degrees, 360);
    }

    public double bearing(double x, double z) {
        return wrap(Math.toDegrees(Math.atan2(position.x - x, z - position.z)) - yaw);
    }

    public record Controls(double forward, double left, boolean up, boolean down, double yaw) {}

    private static final int SPOOL_TICKS = 60;
    private int spool;
    private double vx, vz, yaw;
    public boolean landed() { return spool == 0; }
    public boolean signal() { return spool == 1; }
    private int coasting;
    public double rotor() {
        return (0.15 + 0.85 * spool / SPOOL_TICKS) * (1 - coasting / 60.0);
    }

    public boolean airborne() { return spool == SPOOL_TICKS; }

    public interface Airspace {
        /** True when the skids and cabin clear the world at this deck height. */
        boolean clear(Point deck);
        /** True when both skids have solid support immediately underneath. */
        boolean supported(Point deck);
    }

    public void tick(UUID id, Controls input, Airspace sky) {
        boolean piloted = pilot != null && pilot.equals(id);
        boolean idling = landed() && !(piloted && input.up && !input.down);
        boolean aboveReserve = heat > CAPACITY / 5;
        heat = Math.max(0, heat - (idling ? 1 : 4) * (lampOn ? 13 : 10));
        if (lampOn && heat == 0) lamp(copilot, false);
        alarm = aboveReserve && heat <= CAPACITY / 5;
        coasting = heat == 0 ? Math.min(60, coasting + 1) : 0;
        if (heat == 0) piloted = false;
        if (!airborne()) {
            if (!piloted || input.down) spool = 0;
            else if (spool > 0 || input.up) spool++;
            if (airborne()) {
                Point lift = new Point(position.x, position.y + 0.3, position.z);
                if (sky.clear(lift)) position = lift;
                else spool = 0;
            }
            return;
        }
        if (piloted) {
            double previousYaw = yaw;
            yaw = wrap(yaw + Math.clamp(wrap(input.yaw - yaw), -3, 3));
            if (yaw != previousYaw && !sky.clear(position)) yaw = previousYaw;
        }
        Point aim = piloted ? world(0.42 * input.left, 0, 0.65 * input.forward) : position;
        vx = approach(vx, aim.x - position.x, 0.055);
        vz = approach(vz, aim.z - position.z, 0.055);
        double altitude = position.y + (heat == 0 ? -0.10 : !piloted ? 0 : input.up ? 0.25 : input.down ? -0.25 : 0);
        Point move = new Point(position.x + vx, position.y, position.z + vz);
        if (vx != 0 || vz != 0) {
            if (sky.clear(move)) position = move;
            else vx = vz = 0;
        }
        if (altitude == position.y) return;
        Point vertical = new Point(position.x, altitude, position.z);
        if (sky.clear(vertical)) position = vertical;
        else if (altitude < position.y) {
            // Level the skids before touching down if the low side meets terrain first.
            double oldRoll = roll, oldPitch = pitch;
            roll = pitch = 0;
            if (!sky.clear(position)) {
                roll = oldRoll;
                pitch = oldPitch;
                return;
            }
            if (sky.clear(vertical)) {
                position = vertical;
                return;
            }
            Point ground = new Point(position.x, Math.floor(position.y), position.z);
            if (sky.clear(ground) && sky.supported(ground)) {
                position = ground;
                spool = 0;
                vx = vz = 0;
            }
        }
    }

    private static double approach(double from, double to, double step) {
        return from < to ? Math.min(to, from + step) : Math.max(to, from - step);
    }
}
