package dev.hypergamy.mixin;

import dev.hypergamy.client.Stage;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class HandUsedMixin {
    @Inject(method = "itemUsed", at = @At("HEAD"), cancellable = true)
    private void hypergamy$still(InteractionHand hand, CallbackInfo info) {
        if (Stage.onlyShown(hand)) info.cancel();
    }
}
