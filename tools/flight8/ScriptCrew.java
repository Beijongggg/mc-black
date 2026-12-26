package dev.beijong.mcblack.checks;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.player.Input;

import java.util.UUID;

/** Server players with in-memory connections, following vanilla GameTestHelper. No extra renderers. */
record ScriptCrew(ServerPlayer player, EmbeddedChannel channel) {
    static ScriptCrew join(MinecraftServer server, int index) {
        var profile = new GameProfile(UUID.randomUUID(), "Crew" + index);
        var cookie = CommonListenerCookie.createInitial(profile, false);
        var player = new ServerPlayer(server, server.overworld(), profile, cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        var channel = new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        return new ScriptCrew(player, channel);
    }

    void command(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "black " + command);
    }

    void verticalInput(boolean jump, boolean shift) {
        var input = new Input(false, false, false, false, jump, shift, false);
        player.connection.handlePlayerInput(new ServerboundPlayerInputPacket(input));
    }

    // Embedded connections are absent from the server's network loop. Tick them so movement
    // validation uses this tick's position, including after an in-flight change of seats.
    void tickConnection() {
        player.connection.tick();
        ClientboundPlayerPositionPacket latest = null;
        for (Object packet; (packet = channel.readOutbound()) != null;) {
            if (packet instanceof ClientboundPlayerPositionPacket position) latest = position;
            if (packet instanceof ClientboundKeepAlivePacket ping)
                player.connection.handleKeepAlive(new ServerboundKeepAlivePacket(ping.getId()));
        }
        if (latest != null) {
            player.connection.handleAcceptTeleportPacket(new ServerboundAcceptTeleportationPacket(
                    latest.id(), player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot()));
        }
    }

    void disconnect(MinecraftServer server) {
        server.getPlayerList().remove(player);
        channel.finishAndReleaseAll();
    }
}
