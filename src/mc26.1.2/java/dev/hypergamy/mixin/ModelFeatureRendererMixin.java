package dev.hypergamy.mixin;

import dev.hypergamy.client.Sorrow;
import dev.hypergamy.client.Stage;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelFeatureRenderer.class)
abstract class ModelFeatureRendererMixin {
    @Inject(method = "renderModel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/Model;setupAnim(Ljava/lang/Object;)V", shift = At.Shift.AFTER))
    private void hypergamy$pose(SubmitNodeStorage.ModelSubmit<?> submit, RenderType type, VertexConsumer buffer, OutlineBufferSource outline, MultiBufferSource.BufferSource crumbling, CallbackInfo info) {
        Sorrow.restore();
        Stage.pose(submit.state(), submit.model());
    }

    @Inject(method = "renderModel", at = @At("RETURN"))
    private void hypergamy$posed(SubmitNodeStorage.ModelSubmit<?> submit, RenderType type, VertexConsumer buffer, OutlineBufferSource outline, MultiBufferSource.BufferSource crumbling, CallbackInfo info) {
        Sorrow.restore();
    }
}
