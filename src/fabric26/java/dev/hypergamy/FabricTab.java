package dev.hypergamy;

import net.minecraft.world.item.CreativeModeTab;

final class FabricTab {
    private FabricTab() {}

    static CreativeModeTab.Builder builder() { return net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab.builder(); }
}
