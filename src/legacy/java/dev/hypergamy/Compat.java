package dev.hypergamy;

import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.item.Item;

/** The calls that differ between game versions: 1.20.1 and 1.21.1. */
public final class Compat {
    private Compat() {}

    public static ResourceLocation id(String path) { return ResourceLocation.tryBuild(Hypergamy.ID, path); }
    static Item.Properties properties(String name) { return new Item.Properties(); }
    static SoundEvent sound(String name) { return SoundEvent.createVariableRangeEvent(id(name)); }
    static Set<String> tags(Entity entity) { return entity.getTags(); }
    static void overlay(ServerPlayer player, Component text) { player.displayClientMessage(text, true); }

    static LivingEntity dragon(Entity part) { return part instanceof EnderDragonPart p ? p.parentMob : null; }
    static boolean isIn(Entity entity, String tag) { return entity.getType().is(TagKey.create(Registries.ENTITY_TYPE, id(tag))); }


    static void kill(ServerLevel level, LivingEntity mob) {
        var type = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, id("hypergamy")));
        var source = new DamageSource(type);
        mob.hurt(source, Float.MAX_VALUE);
        if (mob.isDeadOrDying()) return;
        mob.setHealth(0);
        mob.die(source);
    }
}
