package dev.beijong.mcblack.mixin;

import dev.beijong.mcblack.FlightPiece;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class ControlMixin {
    // The pilot needs Shift for descent. Only server-owned flight seats use /black leave.
    @Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
    private void mcblack$stayAboard(CallbackInfoReturnable<Boolean> result) {
        if (((Player) (Object) this).getVehicle() instanceof FlightPiece) result.setReturnValue(false);
    }
}
