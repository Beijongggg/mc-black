package dev.beijong.mcblack;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Local walking is driven by ordinary input packets. Only the server moves the deck. */
record DeckSync(Flight.Point feet) implements CustomPacketPayload {
    static final Type<DeckSync> TYPE = new Type<>(Identifier.parse("mcblack:deck"));

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, StreamCodec.ofMember(DeckSync::write, DeckSync::read));
    }

    static void send(ServerPlayer player, Flight.Point feet) {
        if (player != null && ServerPlayNetworking.canSend(player, TYPE)) {
            ServerPlayNetworking.send(player, new DeckSync(feet));
        }
    }

    static void stand(ServerPlayer player, Flight.Point feet) {
        player.setPos(feet.x(), feet.y(), feet.z());
        player.setDeltaMovement(Vec3.ZERO);
        player.setOnGround(true);
        player.fallDistance = 0;
        player.level().getChunkSource().move(player);
        send(player, feet);
    }

    @Override public Type<DeckSync> type() { return TYPE; }

    private void write(FriendlyByteBuf out) {
        out.writeBoolean(feet != null);
        if (feet != null) out.writeDouble(feet.x()).writeDouble(feet.y()).writeDouble(feet.z());
    }

    private static DeckSync read(FriendlyByteBuf in) {
        return new DeckSync(in.readBoolean() ? new Flight.Point(in.readDouble(), in.readDouble(), in.readDouble()) : null);
    }
}
