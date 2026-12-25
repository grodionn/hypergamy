package dev.hypergamy;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Big monsters are made of hitboxes that are entities of their own; each loader and some mods have their own kind. */
final class Owner {
    private static final Map<Class<?>, Optional<Method>> GETTERS = new HashMap<>();

    private Owner() {}

    /** @return the creature itself, or the one this hitbox belongs to, or null */
    static LivingEntity of(Entity entity) {
        if (entity instanceof LivingEntity living) return living;
        LivingEntity dragon = Compat.dragon(entity);
        if (dragon != null) return dragon;
        Method getter = GETTERS.computeIfAbsent(entity.getClass(), type -> {
            try {
                Method found = type.getMethod("getParent");
                return Entity.class.isAssignableFrom(found.getReturnType()) ? Optional.of(found) : Optional.empty();
            } catch (ReflectiveOperationException | LinkageError e) {
                return Optional.empty();
            }
        }).orElse(null);
        if (getter == null) return null;
        try {
            return getter.invoke(entity) instanceof LivingEntity living ? living : null;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
