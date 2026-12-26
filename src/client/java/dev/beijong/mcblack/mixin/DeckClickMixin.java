package dev.beijong.mcblack.mixin;

import dev.beijong.mcblack.DeckClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class DeckClickMixin {
    @Shadow private int rightClickDelay;

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void mcblack$useDeck(CallbackInfo ci) {
        Minecraft client = (Minecraft) (Object) this;
        if (DeckClient.focus() == 2 && client.player != null) {
            client.getConnection().sendCommand("black use");
            rightClickDelay = 4;
            ci.cancel();
        }
    }
}
