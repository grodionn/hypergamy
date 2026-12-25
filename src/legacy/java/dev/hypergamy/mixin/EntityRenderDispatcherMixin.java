package dev.hypergamy.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.hypergamy.client.Stage;
import dev.hypergamy.client.Sorrow;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
abstract class EntityRenderDispatcherMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void hypergamy$begin(Entity entity, double x, double y, double z, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo info) {
        Sorrow.begin();
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void hypergamy$end(Entity entity, double x, double y, double z, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo info) {
        Sorrow.restore();
        Stage.finish(entity, x, y, z, partialTick, pose, buffers, light);
    }
}
