package dev.hypergamy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** config/hypergamy.json. A file that cannot be read is left alone and the defaults are used. */
public final class HypergamyConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    static HypergamyConfig current = new HypergamyConfig();

    /** How far away a monster can be shown the leaflet, in blocks. */
    int sightRange = 48;
    /** false: every hostile mob reacts. true: only monsters of horror mods. */
    boolean onlyHorrorMods = false;
    /** Tell players nearby whose heart was broken. */
    boolean announce = true;
    /** More monsters: "mod:entity" or a whole mod as "mod:*". */
    List<String> extraMobs = new ArrayList<>();
    /** Monsters that stay calm, written the same way. */
    List<String> excludedMobs = new ArrayList<>();

    static void load(Path dir) {
        Path file = dir.resolve("hypergamy.json");
        try {
            if (Files.exists(file)) {
                HypergamyConfig read = GSON.fromJson(Files.readString(file), HypergamyConfig.class);
                if (read != null) current = read;
            } else {
                Files.createDirectories(dir);
                Files.writeString(file, GSON.toJson(current));
            }
        } catch (IOException | RuntimeException e) {
            Hypergamy.LOG.warn("Cannot use {}, going on with the defaults", file, e);
            current = new HypergamyConfig();
        }
        if (current.extraMobs == null) current.extraMobs = new ArrayList<>();
        if (current.excludedMobs == null) current.excludedMobs = new ArrayList<>();
        current.sightRange = Math.max(2, Math.min(64, current.sightRange));
    }
}
