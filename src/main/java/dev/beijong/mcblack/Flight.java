package dev.beijong.mcblack;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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

    public Point position() { return position; }
    public UUID pilot() { return pilot; }
    public UUID copilot() { return copilot; }
    public Map<UUID, Point> crew() { return Collections.unmodifiableMap(crew); }
    public int aboard() { return crew.size(); }
    public int fuelPercent() { return 40; }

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

    public void remove(UUID id) {
        crew.remove(id);
        if (id.equals(pilot)) pilot = null;
        if (id.equals(copilot)) copilot = null;
    }

    public Point passenger(UUID id) {
        Point p = crew.get(id);
        return world(p.x, p.y, p.z);
    }

    public Point world(double x, double y, double z) {
        double sin = Math.sin(Math.toRadians(yaw)), cos = Math.cos(Math.toRadians(yaw));
        return new Point(position.x + x * cos - z * sin, position.y + y, position.z + x * sin + z * cos);
    }

    public Point local(double x, double y, double z) {
        double sin = Math.sin(Math.toRadians(yaw)), cos = Math.cos(Math.toRadians(yaw));
        double dx = x - position.x, dz = z - position.z;
        return new Point(dx * cos + dz * sin, y - position.y, dz * cos - dx * sin);
    }

    public boolean canBoard(Point p) {
        Point delta = local(p.x, p.y, p.z);
        return !airborne() && Math.abs(delta.y) <= 2 && Math.hypot(delta.x, delta.z) <= 6;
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
    public double rotor() { return 0.15 + 0.85 * spool / SPOOL_TICKS; }

    public boolean airborne() { return spool == SPOOL_TICKS; }

    public interface Airspace {
        /** True when the skids and cabin clear the world at this deck height. */
        boolean clear(Point deck);
        /** True when both skids have solid support immediately underneath. */
        boolean supported(Point deck);
    }

    public void tick(UUID id, Controls input, Airspace sky) {
        boolean piloted = pilot != null && pilot.equals(id);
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
        double altitude = position.y + (!piloted ? 0 : input.up ? 0.25 : input.down ? -0.25 : 0);
        Point move = new Point(position.x + vx, position.y, position.z + vz);
        if (vx != 0 || vz != 0) {
            if (sky.clear(move)) position = move;
            else vx = vz = 0;
        }
        if (altitude == position.y) return;
        Point vertical = new Point(position.x, altitude, position.z);
        if (sky.clear(vertical)) position = vertical;
        else if (altitude < position.y) {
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
