package dev.hypergamy.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.hypergamy.client.Stage;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** GeckoLib and AzureLib draw entities without the game's own renderer. Applied only where they are installed. */
@Pseudo
@Mixin(targets = {"software.bernie.geckolib.renderer.GeoEntityRenderer", "mod.azure.azurelib.renderer.GeoEntityRenderer",
        "mod.azure.azurelib.common.api.client.renderer.GeoEntityRenderer"}, remap = false)
abstract class GeoEntityRendererMixin {
    @Inject(method = "actuallyRender*", at = @At(value = "INVOKE", target = "handleAnimations", shift = At.Shift.AFTER), remap = false, require = 0)
    private void hypergamy$act(PoseStack pose, Entity entity, @Coerce Object model, RenderType type, MultiBufferSource buffers, VertexConsumer buffer, boolean again,
                               float partialTick, int light, int overlay, float red, float green, float blue, float alpha, CallbackInfo info) {
        Stage.actGeo(entity, partialTick, model, pose, light);
    }
}
