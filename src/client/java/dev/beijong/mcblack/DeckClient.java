package dev.beijong.mcblack;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.phys.Vec3;

public final class DeckClient implements ClientModInitializer {
    private static byte focus = DeckFocus.NONE;
    private Flight.Point feet;

    public static byte focus() { return focus; }
    private int silence;

    @Override public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(DeckSync.TYPE, (frame, context) -> {
            feet = frame.feet();
            focus = frame.focus();
            silence = 0;
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { feet = null; focus = DeckFocus.NONE; });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (feet == null || client.player == null) return;
            if (++silence > 10 || !client.player.isAlive()) {
                feet = null;
                focus = DeckFocus.NONE;
                return;
            }
            var player = client.player;
            player.setPos(feet.x(), feet.y(), feet.z());
            player.setDeltaMovement(Vec3.ZERO);
            player.setOnGround(true);
            player.fallDistance = 0;
        });
    }
}
