package dev.hypergamy;

import net.minecraft.world.item.CreativeModeTab;

final class FabricTab {
    private FabricTab() {}

    static CreativeModeTab.Builder builder() { return net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup.builder(); }
}
