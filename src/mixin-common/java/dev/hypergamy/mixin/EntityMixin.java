package dev.hypergamy.mixin;

import dev.hypergamy.Heartbreak;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Many horror mobs vanish when they are looked at. Not while they cry. */
@Mixin(value = Entity.class, priority = 500)
abstract class EntityMixin {
    @Inject(method = "setRemoved", at = @At("HEAD"), cancellable = true)
    private void hypergamy$stay(Entity.RemovalReason reason, CallbackInfo info) {
        if (reason.shouldDestroy() && Heartbreak.keeps((Entity) (Object) this)) info.cancel();
    }
}
