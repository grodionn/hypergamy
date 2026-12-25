package dev.hypergamy;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/**
 * Decides whom the leaflet can break: everything hostile, and every creature of a horror mod.
 *
 * <p>There are hundreds of such mods and new ones appear weekly, so besides the entity tag
 * {@code #hypergamy:horror_mobs} and the config, a mod counts as a horror mod by what it says about itself: its id,
 * name and description.
 */
public final class HorrorMobs {
    /** Words that make a horror mod wherever they stand: id, name or description. */
    private static final Pattern ANYWHERE = Pattern.compile("horror|dweller|creepypasta|cryptid|"
            + "\\bscp\\b|\\bscp[-_ ]?\\d|хоррор|ужас|страшн");
    /** Names of popular horror mods and creatures; looked for in the id and the name only. */
    private static final Pattern NAMED = Pattern.compile("(^|[^a-z])scp|from[ _]?the[ _]?(fog|shadow)|the[ _]?obsessed|"
            + "\\barphex\\b|phobia|the[ _]?anomaly|mimicer|mimicked|boiled[ _]?one|the[ _]?silence|no[ _]?moon|john[ _]?mod|"
            + "doctor[ _]?nowhere|boy[ _]?and[ _]?the[ _]?bath|wendigo|siren[ _]?head|skin[ _]?walker|slender|herobrine|"
            + "weeping[ _]?angel|backrooms|nightmare|stalker|irritator|paranoia|error[ _]?(404|422)|playmate|"
            + "root[ _]?of[ _]?fear|gigeresque|the[ _]?null|in[ _]?the[ _]?corners|hollow[ _]?steve|bigfoot|sasquatch|"
            + "tortured|its[ _]?not[ _]?real|revervox|antlers|cartoon[ _]?(cat|dog)|sonic[ _.]?exe|\\.jar$|"
            + "whispering[ _]?spirit|\\bchp\\b|chp[ _]?core|sonicraft|heard[ _]?it[ _]?too|the[ _]?experiment|lurking[ _]?depths|abomination|"
            + "one[ _]?who[ _]?slashes|red[ _]?eye[ _]?barry|breach[ _]?happened|scary|the[ _]?knocker|goatman|\\brake\\b|poppy[ _]?playtime|fnaf|freddy");
    /** Entity ids that give a horror creature away even inside a mod about something else. */
    private static final Pattern CREATURE = Pattern.compile("dweller|wendigo|siren_?head|skin_?walker|slender|herobrine|"
            + "weeping_?angel|boiled_?one|^scp_?\\d|cartoon_?cat|goatman|stalker");

    private static final Set<String> HORROR_MODS = new TreeSet<>();

    private HorrorMobs() {}

    static void scan(List<Hypergamy.ModInfo> mods) {
        HORROR_MODS.clear();
        for (var mod : mods) if (!mod.id().equals(Hypergamy.ID) && isHorrorMod(mod)) HORROR_MODS.add(mod.id());
        Hypergamy.LOG.info("Horror mods whose monsters can read: {}", HORROR_MODS.isEmpty() ? "none installed" : HORROR_MODS);
    }

    static boolean isHorrorMod(Hypergamy.ModInfo mod) {
        if (mod.id().equals("minecraft") || mod.id().equals("java")) return false;
        String title = lower(mod.id()) + "\n" + lower(mod.name());
        return ANYWHERE.matcher(title + "\n" + lower(mod.description())).find()
                || NAMED.matcher(lower(mod.id())).find() || NAMED.matcher(lower(mod.name())).find();
    }

    static boolean test(Entity entity) {
        if (!(entity instanceof LivingEntity) || entity instanceof Player || entity instanceof ArmorStand) return false;
        String id = EntityType.getKey(entity.getType()).toString();
        int colon = id.indexOf(':');
        String mod = id.substring(0, colon), name = id.substring(colon + 1);
        HypergamyConfig config = HypergamyConfig.current;
        if (listed(config.excludedMobs, id, mod) || Compat.isIn(entity, "immune")) return false;
        if (listed(config.extraMobs, id, mod) || Compat.isIn(entity, "horror_mobs")) return true;
        if (!config.onlyHorrorMods && isHostile(entity)) return true;
        // Villagers, pets and livestock of a horror mod are not its monsters.
        if (!(entity instanceof Mob) || entity instanceof AgeableMob || mod.equals("minecraft")) return false;
        return HORROR_MODS.contains(mod) || CREATURE.matcher(name).find();
    }

    /** Hostile by nature, or a neutral creature that is after someone right now. */
    private static boolean isHostile(Entity entity) {
        return entity instanceof Enemy || entity.getType().getCategory() == MobCategory.MONSTER
                || entity instanceof Mob mob && mob.getTarget() != null;
    }

    private static boolean listed(List<String> list, String id, String mod) {
        return list.contains(id) || list.contains(mod + ":*");
    }

    private static String lower(String text) { return text == null ? "" : text.toLowerCase(Locale.ROOT); }
}
