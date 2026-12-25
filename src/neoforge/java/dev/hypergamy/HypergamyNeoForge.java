package dev.hypergamy;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(Hypergamy.ID)
public final class HypergamyNeoForge {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public HypergamyNeoForge(IEventBus modBus) {
        Hypergamy.init(FMLPaths.CONFIGDIR.get(), ModList.get().getMods().stream()
                .map(m -> new Hypergamy.ModInfo(m.getModId(), m.getDisplayName(), m.getDescription())).toList());
        modBus.addListener(RegisterEvent.class, event -> {
            ResourceKey key = event.getRegistryKey();
            Hypergamy.register(key, (name, value) -> event.register(key, Compat.id(name), () -> value));
            if (key.equals(Registries.CREATIVE_MODE_TAB))
                event.register(Registries.CREATIVE_MODE_TAB, Compat.id("tab"), () -> Hypergamy.tab(CreativeModeTab.builder()));
        });
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, event -> Heartbreak.tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, event -> Heartbreak.serverStopped());
    }
}
