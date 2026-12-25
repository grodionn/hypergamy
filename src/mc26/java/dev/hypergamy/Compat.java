package dev.hypergamy;

import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.item.Item;

/** The calls that differ between game versions: 26.x. */
public final class Compat {
    private Compat() {}

    public static Identifier id(String path) { return Identifier.fromNamespaceAndPath(Hypergamy.ID, path); }
    static Item.Properties properties(String name) { return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(name))); }
    static SoundEvent sound(String name) { return SoundEvent.createVariableRangeEvent(id(name)); }
    static Set<String> tags(Entity entity) { return entity.entityTags(); }
    static void overlay(ServerPlayer player, Component text) { player.sendOverlayMessage(text); }

    static LivingEntity dragon(Entity part) { return part instanceof EnderDragonPart p ? p.parentMob : null; }
    static boolean isIn(Entity entity, String tag) {
        return BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(entity.getType()).is(TagKey.create(Registries.ENTITY_TYPE, id(tag)));
    }


    static void kill(ServerLevel level, LivingEntity mob) {
        var type = level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE)
                .getOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, id("hypergamy")));
        var source = new DamageSource(type);
        mob.hurtServer(level, source, Float.MAX_VALUE);
        if (mob.isDeadOrDying()) return;
        mob.setHealth(0);
        mob.die(source);
    }
}
