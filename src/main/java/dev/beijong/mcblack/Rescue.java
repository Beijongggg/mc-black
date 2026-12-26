package dev.beijong.mcblack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The same moving line drives both the block projections and the player's feet. */
final class Rescue {
    private final Sortie sortie;
    private final RopeLadder ladder;
    private final List<FlightPiece> pieces = new ArrayList<>();

    Rescue(Sortie sortie) {
        this.sortie = sortie;
        this.ladder = sortie.ladder;
    }

    String handle(ServerPlayer player, boolean lower) {
        if (!sortie.flight.crew().containsKey(player.getUUID())) return "请由机上队员操作绳梯。";
        if (lower) {
            ladder.lower();
            return "右舱门已放梯。梯口 Shift + 空格下梯，靠近梯子按空格攀爬。";
        }
        if (!ladder.haul()) {
            String warning = "梯上还有 " + ladder.hangers().size() + " 人，暂不能收梯！";
            for (var other : sortie.level.players()) {
                if (other != player && (ladder.holding(other.getUUID()) || sortie.flight.crew().containsKey(other.getUUID())))
                    other.sendSystemMessage(Component.literal(warning));
            }
            return warning;
        }
        clear();
        return "已收梯。";
    }

    void tick() {
        if (!ladder.deployed()) return;
        for (UUID id : ladder.hangers()) {
            var p = sortie.player(id);
            if (p == null || !p.isAlive() || p.isSpectator()) sortie.remove(id);
        }
        ladder.tick();
        var a = ladder.head();
        var b = ladder.foot();
        var start = new Vec3(a.x(), a.y(), a.z());
        var hit = sortie.level.clip(new ClipContext(start, new Vec3(b.x(), b.y(), b.z()),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        if (hit.getType() != HitResult.Type.MISS) ladder.stopAt(start.distanceTo(hit.getLocation()));
        render();
        for (var p : sortie.level.players()) {
            if (!sortie.crewMember(p.getUUID()) || !p.isAlive() || p.isSpectator() || p.isPassenger()) continue;
            var input = p.getLastClientInput();
            UUID id = p.getUUID();
            if (!ladder.holding(id)) {
                if (!input.jump()) continue;
                if (sortie.flight.walking(id)) {
                    if (!input.shift() || !ladder.descend(id)) continue;
                } else if (input.shift() || !ladder.grab(id, new Flight.Point(p.getX(), p.getY(), p.getZ()))) {
                    continue;
                }
                p.sendSystemMessage(Component.literal("已抓梯。空格或 W 上，Shift 或 S 下。悬空松手用 /black leave。"));
            }
            int direction = input.shift() || input.backward() ? -1 : input.jump() || input.forward() ? 1 : 0;
            var feet = ladder.climb(id, direction);
            if (ladder.holding(id) || sortie.flight.walking(id)) {
                DeckSync.stand(p, feet, sortie.deck);
            } else {
                DeckSync.send(p, null);
                p.sendOverlayMessage(Component.empty());
                p.teleportTo(feet.x(), feet.y(), feet.z());
            }
        }
    }

    void clear() {
        pieces.forEach(FlightPiece::discard);
        pieces.clear();
    }

    private void render() {
        var a = ladder.head();
        var b = ladder.foot();
        float length = (float) ladder.length();
        if (length < .1f) {
            clear();
            return;
        }
        var axis = new Quaternionf().rotationTo(0, -1, 0,
                (float)(b.x() - a.x()), (float)(b.y() - a.y()), (float)(b.z() - a.z()))
                .rotateY((float) Math.toRadians(-sortie.flight.yaw()));
        int index = 0;
        for (float side : new float[]{-.43f, .43f}) {
            part(index++, Blocks.STRIPPED_SPRUCE_LOG, axis, -.055f, -length, side - .055f, .11f, length, .11f);
            part(index++, Blocks.IRON_BLOCK, axis, -.06f, -.14f, side - .06f, .64f, .14f, .12f);
        }
        for (float d = .25f; d <= length; d += .5f) {
            Block wood = d + .5f > length ? Blocks.CONCRETE.yellow() : Blocks.BIRCH_PLANKS;
            part(index++, wood, axis, -.075f, -d, -.43f, .15f, .10f, .86f);
        }
        while (pieces.size() > index) pieces.removeLast().discard();
    }

    private void part(int i, Block block, Quaternionf axis,
                      float x, float y, float z, float width, float height, float depth) {
        if (i == pieces.size()) pieces.add(null);
        var piece = pieces.get(i);
        boolean spawn = piece == null || piece.isRemoved();
        if (spawn) piece = new FlightPiece(sortie.level);
        piece.block(block.defaultBlockState());
        piece.shape(ladder.head(), axis, new Vector3f(x, y, z), new Vector3f(width, height, depth));
        if (spawn) {
            sortie.level.addFreshEntity(piece);
            pieces.set(i, piece);
        }
    }
}
