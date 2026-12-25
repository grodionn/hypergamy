package dev.hypergamy.mixin;

import dev.hypergamy.client.Sorrow;
import dev.hypergamy.client.Stage;

import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelFeatureRenderer.class)
abstract class ModelFeatureRendererMixin {
    @Inject(method = "prepareModel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/Model;setupAnim(Ljava/lang/Object;)V", shift = At.Shift.AFTER))
    private void hypergamy$pose(ModelFeatureRenderer.Submit<?> submit, CallbackInfo info) {
        Sorrow.restore();
        Stage.pose(submit.state(), submit.model());
    }

    @Inject(method = "prepareModel", at = @At("RETURN"))
    private void hypergamy$posed(ModelFeatureRenderer.Submit<?> submit, CallbackInfo info) {
        Sorrow.restore();
    }
}
