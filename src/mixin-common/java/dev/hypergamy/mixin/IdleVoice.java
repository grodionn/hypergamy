package dev.hypergamy.mixin;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The sound a monster makes when it has nothing to do. */
@Mixin(Mob.class)
public interface IdleVoice {
    @Invoker("getAmbientSound")
    SoundEvent hypergamy$idle();
}
