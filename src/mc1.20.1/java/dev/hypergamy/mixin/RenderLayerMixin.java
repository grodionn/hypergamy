package dev.hypergamy.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.hypergamy.client.Stage;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderLayer.class)
abstract class RenderLayerMixin {
    @Inject(method = "renderColoredCutoutModel", at = @At("HEAD"))
    private static void hypergamy$actAgain(EntityModel<?> model, ResourceLocation texture, PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity, float red, float green, float blue, CallbackInfo info) {
        Stage.actAgain(entity, model);
    }
}
