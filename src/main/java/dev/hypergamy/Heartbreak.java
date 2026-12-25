package dev.hypergamy;

import dev.hypergamy.mixin.HurtVoice;
import dev.hypergamy.mixin.IdleVoice;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One monster that was shown the leaflet. The server holds it still, plays the sounds and ends it; clients act the scene
 * out on the monster's own model (see client.Actor), told only how old the scene is.
 */
public final class Heartbreak {
    /** A click holds the leaflet up for this long; holding the button renews it. */
    private static final int SHOWN = 10;
    /** Kept in the save, so that a monster frozen when the game was closed is picked up again. */
    private static final String CRYING = "hypergamy_crying", OLD_GUN = "hypergamy_gun";
    private static final Map<UUID, Heartbreak> ACTIVE = new HashMap<>();
    private static final Map<UUID, Integer> SHOWING = new HashMap<>();

    /** After a pause or a hang the scene goes on from where it was, at most this many ticks later. */
    private static final int MOST = 20;
    /** Set for the moment in which a monster is made to die, and for the one in which it is taken away. */
    private static boolean ending, removable;

    private final ServerLevel level;
    private final LivingEntity mob;
    private final Vec3 place;
    private final float yaw;
    private int age;
    private double owed = 1;
    private long before = System.nanoTime();

    private Heartbreak(ServerLevel level, LivingEntity mob, float yaw) {
        this.level = level;
        this.mob = mob;
        this.place = mob.position();
        this.yaw = yaw;
    }

    public static void serverStopped() {
        ACTIVE.clear();
        SHOWING.clear();
    }

    /** The player turned the leaflet round. */
    static void show(ServerPlayer player) { SHOWING.put(player.getUUID(), SHOWN); }

    public static void tick(MinecraftServer server) {
        if (!ACTIVE.isEmpty()) {
            for (Heartbreak h : new ArrayList<>(ACTIVE.values())) if (!h.step()) ACTIVE.remove(h.mob.getUUID());
        }
        if (!SHOWING.isEmpty()) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (SHOWING.containsKey(player.getUUID())) point(player);
            }
            SHOWING.replaceAll((id, left) -> left - 1);
            SHOWING.values().removeIf(left -> left <= 0);
        }
        if (server.getTickCount() % 20 == 0) for (ServerLevel level : server.getAllLevels()) resume(level);
    }

    /** Breaks the heart of whoever's hitbox is under the player's crosshair. */
    private static void point(ServerPlayer player) {
        if (player.isSpectator() || !(player.level() instanceof ServerLevel level)) return;
        LivingEntity reader = target(player);
        if (reader == null || ACTIVE.containsKey(reader.getUUID())) return;
        Vec3 to = player.position().subtract(reader.position());
        start(level, reader, (float) (Math.toDegrees(Math.atan2(to.z, to.x)) - 90));
    }

    static LivingEntity target(ServerPlayer player) {
        Vec3 from = player.getEyePosition(), to = from.add(player.getViewVector(1).scale(HypergamyConfig.current.sightRange));
        Vec3 wall = player.level().clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getLocation();
        LivingEntity nearest = null;
        double best = from.distanceToSqr(wall) + 1e-4;
        for (Entity entity : player.level().getEntities(player, new AABB(from, wall).inflate(1), e -> !e.isRemoved())) {
            LivingEntity owner = Owner.of(entity);
            if (owner == null || owner.isRemoved() || owner.isDeadOrDying() || !HorrorMobs.test(owner)) continue;
            // Far away the crosshair is wider than the monster, so it is forgiven a little.
            AABB box = entity.getBoundingBox().inflate(0.2 + 0.012 * Math.sqrt(entity.distanceToSqr(from)));
            double distance = box.contains(from) ? 0 : box.clip(from, wall).map(from::distanceToSqr).orElse(Double.MAX_VALUE);
            if (distance > best) continue;
            best = distance;
            nearest = owner;
        }
        return nearest;
    }

    /** After the game was closed in the middle, the monster starts over. Pistols left by version 1.0 are cleared away. */
    private static void resume(ServerLevel level) {
        List<Entity> old = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            var tags = Compat.tags(entity);
            if (tags.isEmpty()) continue;
            if (tags.contains(OLD_GUN)) old.add(entity);
            else if (tags.contains(CRYING) && entity instanceof LivingEntity mob && !mob.isRemoved()) start(level, mob, mob.getYRot());
        }
        old.forEach(Entity::discard);
    }

    private static void start(ServerLevel level, LivingEntity mob, float yaw) {
        if (ACTIVE.putIfAbsent(mob.getUUID(), new Heartbreak(level, mob, yaw)) != null) return;
        mob.addTag(CRYING);
        Hypergamy.LOG.debug("Scene begins: {} {}", EntityType.getKey(mob.getType()), mob.getUUID());
    }

    /**
     * While a monster is in the scene nothing else moves it: its own tick is skipped (see ServerLevelMixin and
     * ClientLevelMixin), and nobody else can take it out of the world. A dragon dies its own way after the shot.
     */
    public static boolean holds(Entity entity) {
        if (ACTIVE.isEmpty() || !(entity.level() instanceof ServerLevel)) return false;
        Heartbreak scene = ACTIVE.get(entity.getUUID());
        return scene != null && scene.mob == entity && !(scene.isDragon() && scene.age >= Timeline.SHOT);
    }

    /** Whether something is taking away a monster that is still needed. */
    public static boolean keeps(Entity entity) { return !removable && holds(entity); }

    /** The last shot leaves no second form, no smaller slimes and no other monster in place of the dead one. */
    public static boolean refuses(Entity newcomer) { return ending && newcomer instanceof Mob; }

    private boolean isDragon() { return mob instanceof EnderDragon; }

    /** @return false once there is nothing left to do */
    private boolean step() {
        // Unloaded with its chunk: the tag starts it over when it is back.
        if (mob.isRemoved()) {
            Hypergamy.LOG.debug("Scene broken off at {}: {} {} {}", age, EntityType.getKey(mob.getType()), mob.getUUID(), mob.getRemovalReason());
            return false;
        }
        // The scene keeps to the clock on the wall, as clients do; a server that lags would fall behind what they see.
        long now = System.nanoTime();
        owed += Math.min(MOST, (now - before) / 50_000_000D);
        before = now;
        for (; owed >= 1; owed--) {
            beat();
            age++;
        }
        if (holds(mob)) holdStill();
        if (age < (isDragon() ? Timeline.DRAGON_GIVES_UP : Timeline.GIVE_UP)) return true;
        end();
        return false;
    }

    private void beat() {
        // Repeated, for players who come near in the middle.
        if (age <= Timeline.SHOT && age % 10 == 0) level.broadcastEntityEvent(mob, Timeline.event(age));
        sounds();
        if (age == Timeline.SHOT) shoot();
    }

    private void holdStill() {
        if (mob instanceof Mob m && m.getTarget() != null) m.setTarget(null);
        if (mob.isPassenger()) mob.stopRiding();
        if (mob.isVehicle()) mob.ejectPassengers();
        // So many tears put any fire out.
        mob.clearFire();
        mob.setInvisible(false);
        mob.setDeltaMovement(Vec3.ZERO);
        if (mob.position().distanceToSqr(place) > 0.0025) mob.teleportTo(place.x, place.y, place.z);
        if (mob.position().distanceToSqr(place) > 0.0025) mob.setPos(place.x, place.y, place.z);
        mob.setYRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setYHeadRot(yaw);
        mob.setXRot(0);
        // Nobody else kills it before the shot, and nothing heals it after.
        if (age <= Timeline.SHOT && mob.getHealth() <= 0) mob.setHealth(1);
        if (age > Timeline.SHOT && mob.getHealth() > 0) mob.setHealth(0);
    }

    /**
     * The monster cries with its own voice, the one its mod gave it, only far too high; the bigger it is, the higher.
     * Under it goes the ghast's moan, for those whose own voice is a rattle or a hiss.
     */
    private void sounds() {
        float high = Math.max(1.35F, Math.min(1.9F, 1.25F + mob.getBbHeight() * 0.12F));
        switch (age) {
            case Timeline.WAIL -> {
                own(true, 2.5F, high);
                play(Hypergamy.bawl, 2.5F, 1.5F);
            }
            case Timeline.WAIL + 8 -> own(false, 2F, high);
            case Timeline.WAIL + 14 -> play(Hypergamy.bawl, 2.2F, 1.3F);
            case Timeline.WAIL + 20 -> own(false, 1.6F, high * 1.05F);
            case Timeline.WAIL + 25 -> own(false, 1.4F, high * 0.92F);
            case Timeline.REACH - 3 -> play(Hypergamy.whine, 1.6F, 1.15F);
            case Timeline.DRAW + 6 -> play(Hypergamy.sniff, 2F, 1.25F);
            case Timeline.COCK -> {
                play(Hypergamy.cock, 1.6F, 1.35F);
                play(Hypergamy.slide, 0.7F, 1.8F);
                play(Hypergamy.pop, 1.6F, 0.9F);
            }
            case Timeline.SHOT + 3 -> play(Hypergamy.echo, 4F, 0.85F);
            default -> { }
        }
    }

    private void own(boolean idle, float volume, float pitch) {
        SoundEvent voice = null;
        try {
            if (idle && mob instanceof IdleVoice v) voice = v.hypergamy$idle();
            if (voice == null) voice = ((HurtVoice) mob).hypergamy$hurt(level.damageSources().generic());
        } catch (RuntimeException | LinkageError e) {
            Hypergamy.LOG.debug("{} has lost its voice", mob, e);
        }
        if (voice != null) play(voice, volume, pitch);
    }

    private void shoot() {
        // The crack, its body and a short thump; the echo follows.
        play(Hypergamy.shot, 4F, 1.1F);
        play(Hypergamy.shot, 4F, 0.72F);
        play(Hypergamy.boom, 4F, 2F);
        if (HypergamyConfig.current.announce) {
            Component text = Component.translatable("hypergamy.found_out", mob.getDisplayName());
            for (ServerPlayer player : level.players()) if (player.distanceToSqr(mob) < 48 * 48) Compat.overlay(player, text);
        }
        // The game's own death, for the loot. Mods may turn it down; the monster is taken away all the same.
        alone(() -> Compat.kill(level, mob), false);
    }

    private void end() {
        level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY(0.3), mob.getZ(), 20, 0.3, 0.3, 0.3, 0.01);
        alone(() -> mob.remove(Entity.RemovalReason.KILLED), true);
        // Some horror mobs refuse to go in every way the game knows. The leaflet is stronger.
        if (!mob.isRemoved()) alone(() -> mob.setRemoved(Entity.RemovalReason.KILLED), true);
        Hypergamy.LOG.debug("Scene ends: {} {} gone={}", EntityType.getKey(mob.getType()), mob.getUUID(), mob.isRemoved());
    }

    /** Runs the monster's own code, which may fail or call for help. */
    private void alone(Runnable deed, boolean last) {
        ending = true;
        removable = last;
        try {
            deed.run();
        } catch (RuntimeException | LinkageError e) {
            Hypergamy.LOG.warn("{} does not know how to die", mob, e);
        } finally {
            ending = removable = false;
        }
    }

    private void play(SoundEvent sound, float volume, float pitch) {
        level.playSound(null, mob.getX(), mob.getEyeY(), mob.getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }
}
