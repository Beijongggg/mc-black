package dev.beijong.mcblack.mixin;

import dev.beijong.mcblack.BlackEscape;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
abstract class BuildMixin {
    @Inject(method = "place", at = @At("RETURN"))
    private void mcblack$recordPlacement(BlockPlaceContext context,
                                         CallbackInfoReturnable<InteractionResult> result) {
        if (context.getPlayer() instanceof ServerPlayer player && result.getReturnValue().consumesAction()) {
            BlackEscape.placed(player, context.getClickedPos());
        }
    }
}
