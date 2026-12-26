package dev.beijong.mcblack.mixin;

import dev.beijong.mcblack.BlackEscape;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class DeckMovementMixin {
    @Shadow public ServerPlayer player;
    @Shadow private boolean clientIsFloating;

    // Like a passenger, retain free look while the server supplies the moving floor.
    @Inject(method = "handlePlayerPositionChange", at = @At("HEAD"), cancellable = true)
    private void mcblack$onDeck(double x, double y, double z, float yaw, float pitch,
                                boolean ground, boolean collision, CallbackInfo ci) {
        var sortie = BlackEscape.current();
        if (sortie != null && (sortie.flight().walking(player.getUUID()) || sortie.climbing(player.getUUID()))) {
            player.absSnapRotationTo(Mth.wrapDegrees(yaw), Mth.wrapDegrees(pitch));
            clientIsFloating = false;
            ci.cancel();
        }
    }
}
