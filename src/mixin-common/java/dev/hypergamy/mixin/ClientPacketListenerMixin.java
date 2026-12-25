package dev.hypergamy.mixin;

import dev.hypergamy.client.Sorrow;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
    @Shadow private ClientLevel level;

    @Inject(method = "handleEntityEvent", at = @At("RETURN"))
    private void hypergamy$sorrow(ClientboundEntityEventPacket packet, CallbackInfo info) {
        if (level != null) Sorrow.event(packet.getEntity(level), packet.getEventId());
    }
}
