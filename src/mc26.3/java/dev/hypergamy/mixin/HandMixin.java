package dev.hypergamy.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.hypergamy.client.Stage;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class HandMixin {
    @Inject(method = "submitArmWithItem", at = @At("HEAD"))
    private void hypergamy$turn(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float partialTick, float pitch, InteractionHand hand, float swing, ItemStack stack, float lowered, PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo info) {
        pose.pushPose();
        Stage.turnLeaflet(hand, stack, pose);
    }

    @Inject(method = "submitArmWithItem", at = @At("RETURN"))
    private void hypergamy$turned(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float partialTick, float pitch, InteractionHand hand, float swing, ItemStack stack, float lowered, PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo info) {
        pose.popPose();
    }
}
