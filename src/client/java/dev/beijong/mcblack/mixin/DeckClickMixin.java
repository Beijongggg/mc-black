package dev.beijong.mcblack.mixin;

import dev.beijong.mcblack.DeckClient;
import dev.beijong.mcblack.DeckFocus;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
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
        if (client.player == null || DeckClient.focus() == DeckFocus.NONE) return;
        boolean open = DeckClient.focus() == DeckFocus.OPENABLE && !client.player.isShiftKeyDown();
        if (open || client.player.getMainHandItem().getItem() instanceof BlockItem) {
            client.getConnection().sendCommand(open ? "black use" : "black place");
            rightClickDelay = 4;
            ci.cancel();
        }
    }

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void mcblack$cutDeck(CallbackInfoReturnable<Boolean> ci) {
        Minecraft client = (Minecraft) (Object) this;
        if (client.player == null || DeckClient.focus() == DeckFocus.NONE) return;
        var tool = client.player.getMainHandItem();
        if (tool.is(ItemTags.AXES) || tool.is(ItemTags.PICKAXES)) {
            client.getConnection().sendCommand("black cut");
            ci.setReturnValue(true);
        }
    }
}
