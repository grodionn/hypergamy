package dev.hypergamy.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.hypergamy.client.Actor;
import dev.hypergamy.client.Sorrow;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
abstract class ItemInHandLayerMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V", at = @At("HEAD"), cancellable = true)
    private void hypergamy$letGo(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity, float a, float b, float partialTick, float c, float d, float e, CallbackInfo info) {
        if (Actor.emptyHanded(Sorrow.age(entity, partialTick))) info.cancel();
    }
}
