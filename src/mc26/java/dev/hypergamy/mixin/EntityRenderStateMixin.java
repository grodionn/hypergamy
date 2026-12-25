package dev.hypergamy.mixin;

import dev.hypergamy.client.Stage;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(EntityRenderState.class)
abstract class EntityRenderStateMixin implements Stage.Sad {
    @Unique private float hypergamy$sceneAge = -1;

    @Override public float hypergamy$age() { return hypergamy$sceneAge; }
    @Override public void hypergamy$age(float age) { hypergamy$sceneAge = age; }
}
