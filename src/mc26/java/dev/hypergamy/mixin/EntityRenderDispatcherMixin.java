package dev.hypergamy.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.hypergamy.client.Sorrow;
import dev.hypergamy.client.Stage;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
abstract class EntityRenderDispatcherMixin {
    @Inject(method = "submit", at = @At("HEAD"))
    private void hypergamy$begin(EntityRenderState state, CameraRenderState camera, double x, double y, double z, PoseStack pose, SubmitNodeCollector collector, CallbackInfo info) {
        Sorrow.begin();
    }

    @Inject(method = "submit", at = @At("RETURN"))
    private void hypergamy$end(EntityRenderState state, CameraRenderState camera, double x, double y, double z, PoseStack pose, SubmitNodeCollector collector, CallbackInfo info) {
        Sorrow.restore();
        Stage.finish(state, x, y, z, pose, collector);
    }
}
