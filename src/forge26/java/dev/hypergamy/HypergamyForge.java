package dev.hypergamy;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.RegisterEvent;

@Mod(Hypergamy.ID)
public final class HypergamyForge {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public HypergamyForge(FMLJavaModLoadingContext context) {
        Hypergamy.init(FMLPaths.CONFIGDIR.get(), ModList.getMods().stream()
                .map(m -> new Hypergamy.ModInfo(m.getModId(), m.getDisplayName(), m.getDescription())).toList());
        RegisterEvent.getBus(context.getModBusGroup()).addListener(event -> {
            ResourceKey key = event.getRegistryKey();
            Hypergamy.register(key, (name, value) -> event.register(key, Compat.id(name), () -> value));
            if (key.equals(Registries.CREATIVE_MODE_TAB))
                event.register(Registries.CREATIVE_MODE_TAB, Compat.id("tab"), () -> Hypergamy.tab(CreativeModeTab.builder()));
        });
        TickEvent.ServerTickEvent.Post.BUS.addListener(event -> Heartbreak.tick(event.server()));
        ServerStoppedEvent.BUS.addListener(event -> Heartbreak.serverStopped());
    }
}
