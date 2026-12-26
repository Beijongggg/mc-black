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
record DeckSync(Flight.Point feet, byte focus) implements CustomPacketPayload {
    static final Type<DeckSync> TYPE = new Type<>(Identifier.parse("mcblack:deck"));

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, StreamCodec.ofMember(DeckSync::write, DeckSync::read));
    }

    static void send(ServerPlayer player, Flight.Point feet) {
        if (player != null && ServerPlayNetworking.canSend(player, TYPE)) {
            ServerPlayNetworking.send(player, new DeckSync(feet, DeckFocus.NONE));
        }
    }

    static void stand(ServerPlayer player, Flight.Point feet, Deck deck) {
        player.setPos(feet.x(), feet.y(), feet.z());
        player.setDeltaMovement(Vec3.ZERO);
        player.setOnGround(true);
        player.fallDistance = 0;
        player.level().getChunkSource().move(player);
        if (ServerPlayNetworking.canSend(player, TYPE))
            ServerPlayNetworking.send(player, new DeckSync(feet, deck.focus(player)));
    }

    @Override public Type<DeckSync> type() { return TYPE; }

    private void write(FriendlyByteBuf out) {
        out.writeByte(focus);
        out.writeBoolean(feet != null);
        if (feet != null) out.writeDouble(feet.x()).writeDouble(feet.y()).writeDouble(feet.z());
    }

    private static DeckSync read(FriendlyByteBuf in) {
        byte focus = in.readByte();
        return new DeckSync(in.readBoolean() ? new Flight.Point(in.readDouble(), in.readDouble(), in.readDouble()) : null, focus);
    }
}
