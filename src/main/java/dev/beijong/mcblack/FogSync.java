package dev.beijong.mcblack;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class FogSync implements ModInitializer {
    @Override public void onInitialize() {
        PayloadTypeRegistry.clientboundPlay().register(Frame.TYPE, Frame.CODEC);
    }

    /** Only an active sortie sends frames. The server never accepts a client's lighting verdict. */
    public static void show(ServerLevel level, BlackTide tide, BlackTide.Beam beam) {
        var frame = new Frame(level.dimension().identifier(), tide, beam);
        for (var player : level.players()) {
            if (ServerPlayNetworking.canSend(player, Frame.TYPE)) ServerPlayNetworking.send(player, frame);
        }
    }

    public static boolean lit(ServerLevel level, BlackTide.Beam beam, double x, double y, double z) {
        return beam != null && beam.lit(scene(level), x, y, z);
    }

    static BlackTide.Scene scene(BlockGetter level) {
        return (beam, x, y, z) -> {
            var start = new Vec3(beam.x(), beam.y(), beam.z());
            var hit = level.clip(new ClipContext(start, new Vec3(x, y, z),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (hit.getType() == HitResult.Type.MISS) return null;
            var p = hit.getLocation();
            return new BlackTide.Hit(p.x, p.y, p.z);
        };
    }

    record Frame(Identifier dimension, BlackTide tide, BlackTide.Beam beam) implements CustomPacketPayload {
        static final Type<Frame> TYPE = new Type<>(Identifier.parse("mcblack:fog"));
        static final StreamCodec<FriendlyByteBuf, Frame> CODEC = StreamCodec.ofMember(Frame::write, Frame::read);

        @Override public Type<Frame> type() { return TYPE; }

        private void write(FriendlyByteBuf out) {
            out.writeIdentifier(dimension);
            out.writeVarLong(tide.tick());
            out.writeDouble(tide.frontZ()).writeDouble(tide.crestY());
            out.writeBoolean(beam != null);
            if (beam != null) {
                out.writeDouble(beam.x()).writeDouble(beam.y()).writeDouble(beam.z());
                out.writeDouble(beam.dx()).writeDouble(beam.dy()).writeDouble(beam.dz());
            }
        }

        private static Frame read(FriendlyByteBuf in) {
            var dimension = in.readIdentifier();
            var tide = new BlackTide(in.readVarLong(), in.readDouble(), in.readDouble());
            var beam = in.readBoolean() ? new BlackTide.Beam(in.readDouble(), in.readDouble(), in.readDouble(),
                    in.readDouble(), in.readDouble(), in.readDouble()) : null;
            return new Frame(dimension, tide, beam);
        }
    }
}
