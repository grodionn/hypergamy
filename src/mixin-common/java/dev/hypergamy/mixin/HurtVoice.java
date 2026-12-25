package dev.hypergamy.mixin;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The sound a monster makes when it is hurt; a short one, just right for a sob. */
@Mixin(LivingEntity.class)
public interface HurtVoice {
    @Invoker("getHurtSound")
    SoundEvent hypergamy$hurt(DamageSource source);
}
