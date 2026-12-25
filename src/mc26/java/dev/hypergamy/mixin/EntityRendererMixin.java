package dev.hypergamy.mixin;

import dev.hypergamy.client.Sorrow;
import dev.hypergamy.client.Stage;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void hypergamy$remember(Entity entity, EntityRenderState state, float partialTick, CallbackInfo info) {
        ((Stage.Sad) state).hypergamy$age(Sorrow.age(entity, partialTick));
    }
}
