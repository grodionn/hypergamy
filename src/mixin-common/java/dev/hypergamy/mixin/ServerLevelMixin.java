package dev.hypergamy.mixin;

import dev.hypergamy.Heartbreak;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A monster in the scene does nothing of its own, and nothing takes its place. */
@Mixin(value = ServerLevel.class, priority = 500)
abstract class ServerLevelMixin {
    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void hypergamy$hold(Entity entity, CallbackInfo info) {
        if (!Heartbreak.holds(entity)) return;
        entity.setOldPosAndRot();
        entity.tickCount++;
        info.cancel();
    }

    @Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
    private void hypergamy$noSecondForm(Entity entity, CallbackInfoReturnable<Boolean> info) {
        if (Heartbreak.refuses(entity)) info.setReturnValue(false);
    }
}
