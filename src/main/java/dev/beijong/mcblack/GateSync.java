package dev.beijong.mcblack;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

/** The server owns the opening. Send a clock and anchor, never the individual trails or rocks. */
public final class GateSync implements ModInitializer {
    static final int RANGE = 160;

    @Override public void onInitialize() {
        PayloadTypeRegistry.clientboundPlay().register(Frame.TYPE, Frame.CODEC);
    }

    static void send(ServerLevel level, BlockPos center, GateScene gate, double progress, int age) {
        var frame = new Frame(level.dimension().identifier(), center, gate, progress, age);
        for (var player : level.players()) {
            if ((age < 0 || center.closerToCenterThan(player.position(), RANGE))
                    && ServerPlayNetworking.canSend(player, Frame.TYPE)) ServerPlayNetworking.send(player, frame);
        }
    }

    record Frame(Identifier dimension, BlockPos center, GateScene gate, double progress, int age)
            implements CustomPacketPayload {
        static final Type<Frame> TYPE = new Type<>(Identifier.parse("mcblack:gate"));
        static final StreamCodec<FriendlyByteBuf, Frame> CODEC = StreamCodec.ofMember(Frame::write, Frame::read);

        @Override public Type<Frame> type() { return TYPE; }

        private void write(FriendlyByteBuf out) {
            out.writeIdentifier(dimension);
            out.writeBlockPos(center);
            out.writeBoolean(gate == GateScene.END);
            out.writeFloat((float) progress);
            out.writeVarInt(age);
        }

        private static Frame read(FriendlyByteBuf in) {
            return new Frame(in.readIdentifier(), in.readBlockPos(), in.readBoolean() ? GateScene.END : GateScene.NETHER,
                    in.readFloat(), in.readVarInt());
        }
    }
}
