package dev.hypergamy.client;

import dev.hypergamy.Hypergamy;
import dev.hypergamy.Timeline;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

/** What this client knows about the monsters that are crying, and what the frame being drawn has done so far. */
public final class Sorrow {
    private static final Map<Entity, Scene> SCENES = new WeakHashMap<>();
    /** By identity: some models are records that would compare all their cubes. */
    private static final Map<Object, Rig> RIGS = new com.google.common.collect.MapMaker().weakKeys().makeMap();
    private static final List<Runnable> UNDO = new ArrayList<>();
    private static final List<Rig> POSED = new ArrayList<>();
    private static final Set<Rig> BROKEN = Collections.newSetFromMap(new IdentityHashMap<>());
    private static boolean acted;

    private Sorrow() {}

    /** The scene as this client plays it: its own clock, which only ever goes forward. */
    private static final class Scene {
        float age, last, server;
    }

    /** Entity events reach every client that sees the monster. */
    public static void event(Entity entity, byte event) {
        int age = Timeline.age(event);
        if (age < 0 || entity == null) return;
        Scene scene = SCENES.get(entity);
        if (scene == null) {
            SCENES.put(entity, scene = new Scene());
            scene.age = scene.last = age;
        }
        scene.server = age;
    }

    /**
     * Called for every entity before its tick. @return true if it is acting: its own tick is skipped then, or its mod
     * would go on moving, animating or replacing it.
     */
    public static boolean tick(Entity entity) {
        if (SCENES.isEmpty()) return false;
        Scene scene = SCENES.get(entity);
        if (scene == null) return false;
        boolean dragon = entity instanceof EnderDragon;
        if (scene.age > (dragon ? Timeline.DRAGON_GIVES_UP : Timeline.GIVE_UP + 40)) {
            SCENES.remove(entity);
            return false;
        }
        // Behind the server it hurries, ahead of it slows down. It never jumps back: that would play a part twice.
        float gap = scene.server - scene.age;
        scene.last = scene.age;
        scene.age += gap > 1.5F ? Math.min(3, 1 + gap / 6) : gap < -1.5F ? .5F : 1;
        scene.server++;
        // The first ticks are left to the game: they turn the monster to the player.
        if (scene.age < Timeline.WAIL || dragon && scene.age >= Timeline.SHOT || !(entity instanceof LivingEntity mob)) return false;
        mob.setOldPosAndRot();
        mob.tickCount++;
        mob.yBodyRotO = mob.yBodyRot;
        mob.yHeadRotO = mob.yHeadRot;
        mob.hurtTime = 0;
        mob.deathTime = Math.max(0, Math.min(20, (int) scene.age - Timeline.SHOT - 1));
        return true;
    }

    /** @return the age of the scene, or -1 for someone who is not in one */
    public static float age(Entity entity, float partialTick) {
        Scene scene = SCENES.isEmpty() ? null : SCENES.get(entity);
        if (scene == null) return -1;
        eyesAt(entity.getEyeHeight(), entity.getBbHeight());
        return scene.last + (scene.age - scene.last) * Math.max(0, Math.min(1, partialTick));
    }

    /** Told before a model is read, which has no other way to know where the eyes should be. */
    public static void eyesAt(float eyes, float height) {
        if (height <= 0) return;
        Rig.level = Math.max(.1F, Math.min(1, eyes / height));
        Rig.tall = height;
    }

    public interface Skeleton { Rig read(); }

    /** The rig of a model, found once. @return null for a model nothing can be made of */
    public static Rig rig(Object model, Skeleton skeleton) {
        Rig rig = RIGS.get(model);
        if (rig == null) {
            try {
                rig = skeleton.read();
            } catch (RuntimeException | LinkageError e) {
                Hypergamy.LOG.warn("Cannot read the model {}, its monster acts around its hitbox", model.getClass().getName(), e);
            }
            if (rig == null) rig = new Rig(List.of(), 1, 0);
            Hypergamy.LOG.debug("{}: {}", model.getClass().getName(), rig.describe());
            RIGS.put(model, rig);
        }
        return rig.usable() ? rig : null;
    }

    /** Acts on a model and says so, so that the monster is not given a second pistol. @return false if there is nothing to act on, or it is posed already */
    public static boolean act(Rig rig, float age, Mesh mesh) {
        if (rig == null || BROKEN.contains(rig) || POSED.contains(rig)) return false;
        POSED.add(rig);
        try {
            Actor.act(rig, age, mesh, UNDO);
        } catch (RuntimeException | LinkageError e) {
            // Someone else's model is no reason to crash the game: from now on its monster acts around its hitbox.
            Hypergamy.LOG.warn("Cannot move the model {}", rig.describe(), e);
            BROKEN.add(rig);
            return false;
        }
        if (mesh != null) acted = true;
        return true;
    }

    public static void begin() {
        restore();
        acted = false;
    }

    public static boolean acted() { return acted; }

    /** Models are shared by all monsters of a kind: the next one must find it as it was. */
    public static void restore() {
        for (int i = UNDO.size() - 1; i >= 0; i--) UNDO.get(i).run();
        UNDO.clear();
        POSED.clear();
    }
}
