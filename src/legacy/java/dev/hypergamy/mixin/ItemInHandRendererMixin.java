package dev.hypergamy.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.hypergamy.client.Stage;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class ItemInHandRendererMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void hypergamy$turn(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand, float swing, ItemStack stack, float lowered, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo info) {
        pose.pushPose();
        Stage.turnLeaflet(player, hand, stack, pose);
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    private void hypergamy$turned(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand, float swing, ItemStack stack, float lowered, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo info) {
        pose.popPose();
    }
}
