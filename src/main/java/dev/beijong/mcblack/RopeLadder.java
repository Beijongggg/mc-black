package dev.beijong.mcblack;

import dev.beijong.mcblack.Flight.Point;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** A single swaying line. The grab volume, climbers and rendered rungs sample this same line. */
final class RopeLadder {
    static final double LENGTH = 16;
    private final Flight flight;
    private final Flight.Deck deck;
    private final Map<UUID, Double> climbers = new HashMap<>();
    private int edge;
    private double length;
    private Point head, foot;
    private double vx, vz, lagX, lagZ, speedX, speedZ;

    RopeLadder(Flight flight, Flight.Deck deck) {
        this.flight = flight;
        this.deck = deck;
    }

    boolean deployed() { return head != null; }
    Point head() { return head; }
    Point foot() { return at(length); }
    double length() { return length; }
    void stopAt(double hit) { length = Math.clamp(hit, 0, LENGTH); }

    void lower() {
        if (!deployed()) tickLine();
    }

    Set<UUID> hangers() { return Set.copyOf(climbers.keySet()); }
    void release(UUID id) { climbers.remove(id); }
    boolean holding(UUID id) { return climbers.containsKey(id); }

    boolean descend(UUID id) {
        if (!deployed() || !flight.walking(id) || length < .5) return false;
        Point feet = flight.crew().get(id);
        if (Math.abs(feet.x() - edge) > 1.1 || Math.abs(feet.z()) > 1.2) return false;
        flight.remove(id);
        climbers.put(id, Math.min(.7, length));
        return true;
    }

    boolean haul() {
        if (!climbers.isEmpty()) return false;
        head = foot = null;
        vx = vz = lagX = lagZ = speedX = speedZ = 0;
        return true;
    }

    Point at(double distance) {
        double t = distance / LENGTH;
        return new Point(head.x() + (foot.x() - head.x()) * t, head.y() + (foot.y() - head.y()) * t,
                head.z() + (foot.z() - head.z()) * t);
    }

    boolean grab(UUID id, Point feet) {
        if (!deployed() || length < .5 || holding(id) || flight.crew().containsKey(id)) return false;
        double along = Math.clamp(LENGTH * (head.y() - feet.y()) / (head.y() - foot.y()), 0, length);
        Point near = at(along);
        if (Math.abs(near.y() - feet.y()) > 1.35 || Math.hypot(near.x() - feet.x(), near.z() - feet.z()) > 1.05)
            return false;
        climbers.put(id, along);
        return true;
    }

    Point climb(UUID id, int direction) {
        double along = Math.clamp(climbers.get(id) - direction * .21, 0, length);
        if (along == 0 && direction > 0 && flight.stepAboard(id, edge, deck)) {
            climbers.remove(id);
            return flight.passenger(id);
        }
        if (along == length && direction < 0) climbers.remove(id);
        else climbers.put(id, along);
        // Hang on the outside face, leaving room for the body and first-person view.
        Point rung = at(along);
        double yaw = Math.toRadians(flight.yaw());
        return new Point(rung.x() - .38 * Math.cos(yaw), rung.y(), rung.z() - .38 * Math.sin(yaw));
    }

    void tick() {
        if (deployed()) tickLine();
    }

    private void tickLine() {
        length = LENGTH;
        edge = -1;
        while (edge > -10 && deck.occupied(edge - 1, -1, 0)) edge--;
        Point anchor = flight.world(edge - .99, 0, 0);
        // The airframe carries the top. Acceleration excites the pendulum, drag trails the aircraft.
        double dx = head == null ? 0 : anchor.x() - head.x();
        double dz = head == null ? 0 : anchor.z() - head.z();
        if (Math.hypot(dx, dz) > 2) { // changed dimensions
            dx = dz = vx = vz = 0;
        }
        speedX = .93 * speedX - .024 * lagX - .9 * (dx - vx) - .024 * dx;
        speedZ = .93 * speedZ - .024 * lagZ - .9 * (dz - vz) - .024 * dz;
        lagX += speedX;
        lagZ += speedZ;
        vx = dx;
        vz = dz;
        head = anchor;
        Point plumb = flight.world(edge - .99, -LENGTH, 0);
        double x = plumb.x() - head.x() + lagX;
        double z = plumb.z() - head.z() + lagZ;
        double limit = Math.max(1, Math.hypot(x, z) / 5);
        x /= limit;
        z /= limit;
        foot = new Point(head.x() + x, head.y() - Math.sqrt(LENGTH * LENGTH - x * x - z * z), head.z() + z);
    }
}
