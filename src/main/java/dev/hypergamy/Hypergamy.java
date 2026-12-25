package dev.hypergamy;

import java.nio.file.Path;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Everything the loaders share: content, settings and the start-up call. */
public final class Hypergamy {
    public static final String ID = "hypergamy";
    public static final Logger LOG = LoggerFactory.getLogger("Hypergamy");

    /** What a loader knows about an installed mod. */
    public record ModInfo(String id, String name, String description) {}

    public static Item leaflet;
    /** All of them recordings that come with the game (see sounds.json). */
    static SoundEvent bawl, whine, sniff, pop, cock, slide, shot, boom, echo;

    private Hypergamy() {}

    public static void init(Path configDir, List<ModInfo> mods) {
        HypergamyConfig.load(configDir);
        HorrorMobs.scan(mods);
    }

    /** Creates this mod's entries of one registry. Forge and NeoForge only allow it while that registry is open. */
    public static void register(ResourceKey<?> registry, BiConsumer<String, Object> sink) {
        if (registry.equals(Registries.ITEM)) {
            sink.accept("hypergamy", leaflet = new LeafletItem(Compat.properties("hypergamy").stacksTo(16)));
        } else if (registry.equals(Registries.SOUND_EVENT)) {
            sink.accept("bawl", bawl = Compat.sound("bawl"));
            sink.accept("whine", whine = Compat.sound("whine"));
            sink.accept("sniff", sniff = Compat.sound("sniff"));
            sink.accept("pop", pop = Compat.sound("pop"));
            sink.accept("cock", cock = Compat.sound("cock"));
            sink.accept("shot", shot = Compat.sound("shot"));
            sink.accept("slide", slide = Compat.sound("slide"));
            sink.accept("echo", echo = Compat.sound("echo"));
            sink.accept("boom", boom = Compat.sound("boom"));
        }
    }

    public static CreativeModeTab tab(CreativeModeTab.Builder builder) {
        return builder.title(Component.translatable("itemGroup.hypergamy"))
                .icon(() -> new ItemStack(leaflet))
                .displayItems((parameters, output) -> output.accept(leaflet))
                .build();
    }
}
