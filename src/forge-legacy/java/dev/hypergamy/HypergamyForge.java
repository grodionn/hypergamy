package dev.hypergamy;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

/** Forge 1.20.1 and 1.21.1. The 1.20.1 jar also runs on NeoForge 1.20.1, which kept Forge's packages. */
@Mod(Hypergamy.ID)
public final class HypergamyForge {
    @SuppressWarnings({"unchecked", "rawtypes", "removal"})
    public HypergamyForge() {
        Hypergamy.init(FMLPaths.CONFIGDIR.get(), ModList.get().getMods().stream()
                .map(m -> new Hypergamy.ModInfo(m.getModId(), m.getDisplayName(), m.getDescription())).toList());
        FMLJavaModLoadingContext.get().getModEventBus().addListener((RegisterEvent event) -> {
            ResourceKey key = event.getRegistryKey();
            Hypergamy.register(key, (name, value) -> event.register(key, Compat.id(name), () -> value));
            if (key.equals(Registries.CREATIVE_MODE_TAB))
                event.register(Registries.CREATIVE_MODE_TAB, Compat.id("tab"), () -> Hypergamy.tab(CreativeModeTab.builder()));
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) Heartbreak.tick(ServerLifecycleHooks.getCurrentServer());
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> Heartbreak.serverStopped());
    }
}
