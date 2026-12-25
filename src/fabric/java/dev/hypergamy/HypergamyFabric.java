package dev.hypergamy;

import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;

public final class HypergamyFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        var loader = FabricLoader.getInstance();
        List<Hypergamy.ModInfo> mods = loader.getAllMods().stream().map(mod -> mod.getMetadata())
                .map(m -> new Hypergamy.ModInfo(m.getId(), m.getName(), m.getDescription())).toList();
        Hypergamy.init(loader.getConfigDir(), mods);
        Hypergamy.register(Registries.SOUND_EVENT, (name, value) ->
                Registry.register(BuiltInRegistries.SOUND_EVENT, Compat.id(name), (net.minecraft.sounds.SoundEvent) value));
        Hypergamy.register(Registries.ITEM, (name, value) ->
                Registry.register(BuiltInRegistries.ITEM, Compat.id(name), (net.minecraft.world.item.Item) value));
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Compat.id("tab"), Hypergamy.tab(FabricTab.builder()));
        ServerTickEvents.END_SERVER_TICK.register(Heartbreak::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> Heartbreak.serverStopped());
    }
}
