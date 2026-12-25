package dev.hypergamy.client;

import dev.hypergamy.Timeline;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Acts the scene out on a model, one frame at a time: moves the monster's own head and arms and adds the pistol, the
 * tears and the smoke. Everything follows from the age of the scene, so nothing has to be kept between frames.
 */
public final class Actor {
    /** Clear water with a touch of blue. */
    private static final int TEAR = 0x98D4F0FF, DEEP = 0xE468AEF0, SNOT = 0x78C4F0D0;
    private final Mesh mesh;
    private boolean crowded;
    private final float age, up, ground;
    private final Vector3f upward, forward = new Vector3f(0, 0, -1), right;
    /** The head as it is now: its middle, half its size, and the eyes. */
    private final Vector3f middle = new Vector3f(), half = new Vector3f();
    private final Vector3f[] eyes = {new Vector3f(), new Vector3f()};
    /** Out of the face and up along it. */
    private final Vector3f front = new Vector3f(0, 0, -1), brow;

    private Actor(Mesh mesh, float age, float up, float ground) {
        this.mesh = mesh;
        this.age = age;
        this.up = up;
        this.ground = ground;
        this.upward = new Vector3f(0, up, 0);
        this.right = new Vector3f(forward).cross(upward);
        this.brow = new Vector3f(upward);
    }

    /** Poses the model. @param mesh null to pose it only @param undo gets what puts the model back */
    public static void act(Rig rig, float age, Mesh mesh, List<Runnable> undo) {
        new Actor(mesh, age, rig.up, rig.ground).act(rig, undo);
    }

    /** For a monster whose model is a closed book: everything happens around its hitbox. y points up, it looks along -z. */
    public static void act(float width, float height, float eyeHeight, float age, Mesh mesh) {
        Actor a = new Actor(mesh, age, 1, 0);
        float w = Math.min(width, height) * .32F;
        a.half.set(w, w, w);
        a.middle.set(0, Math.max(w, Math.min(height - w, eyeHeight)), 0);
        for (int i = 0; i < 2; i++) a.eyes[i].set((i * 2 - 1) * w * .5F, a.middle.y, -width * .5F);
        a.props(null);
    }

    /** Sobs come in pairs with a breath between them: 0 at rest, 1 at the height of one. */
    private static float heave(float age) {
        float t = (age - Timeline.WAIL) % 17;
        if (t < 0 || t > 11) return 0;
        float pulse = (float) Math.sin(t / 5.5 * Math.PI);
        return pulse * pulse * (t < 5.5F ? 1 : .7F);
    }

    /** The monster lets go of what it was holding. */
    public static boolean emptyHanded(float age) { return age > Timeline.HIDE; }

    private static float ramp(float t, float from, float length) {
        float k = Math.max(0, Math.min(1, (t - from) / length));
        return k * k * (3 - 2 * k);
    }

    /** The face at some moment: drops go on falling from where it was when they let go of it. */
    private record Face(Vector3f middle, Vector3f half, Vector3f[] eyes, Vector3f front, Vector3f brow) {}

    private Rig rig;
    private float shotSide = 1;
    /** Puts the head back as its own animation left it. */
    private Runnable rest;

    private float at(float from, float length) { return ramp(age, from, length); }
    private float sin(double speed) { return (float) Math.sin(age * speed); }

    // ---- the monster itself -----------------------------------------------------------------------------------

    private void act(Rig rig, List<Runnable> undo) {
        this.rig = rig;
        rest = rig.head.save();
        undo.add(rest);
        moveBody(undo);
        rest = rig.head.save();
        crowded = rig.crowded;
        float wail = at(Timeline.WAIL, 8) * (1 - at(Timeline.HIDE - 4, 10)), hide = at(Timeline.HIDE, 10) * (1 - at(Timeline.REACH - 4, 10));
        float side = rig.arm == null ? 1 : Math.signum(rig.arm.bone.space().transformPosition(new Vector3f(rig.arm.bone.pivot)).sub(rig.head.space().transformPosition(center(rig.face))).dot(right));
        if (side == 0) side = 1;
        shotSide = side;
        moveHead(age);
        Face now = read(new Matrix4f());
        middle.set(now.middle);
        half.set(now.half);
        front.set(now.front);
        brow.set(now.brow);
        for (int i = 0; i < 2; i++) eyes[i].set(now.eyes[i]);

        if (rig.arm == null) {
            if (mesh != null) props(null);
            return;
        }
        Bone arm = rig.arm.bone;
        undo.add(arm.save());
        if (rig.other != null) undo.add(rig.other.bone.save());
        if (rig.crossed != null && !arm.visible()) {
            undo.add(rig.crossed.save());
            rig.crossed.show(false);
            arm.show(true);
            if (rig.other != null) rig.other.bone.show(true);
        }
        pose(rig.arm, side, wail, hide, true);
        if (rig.other != null) pose(rig.other, -side, wail, hide, false);
        if (mesh != null) props(rig.arm);
    }

    /** Where the whole trunk has gone by now, in the space of the model. */
    private Matrix4f leaning = new Matrix4f();
    private static final float KNEEL = 81;

    private static float kneeling(float t) {
        float k = Math.max(0, Math.min(1, (t - Timeline.WAIL + 1) / 5));
        // It drops, not sits down: faster and faster, and a small bounce.
        return k * k * (1 - .1F * (float) Math.sin(Math.max(0, Math.min(1, (t - Timeline.WAIL - 4) / 4)) * Math.PI));
    }

    /**
     * After the soldier on the poster of Platoon: the knees give way, the chest goes out and the arms up to the sky; then it
     * folds over, face in hands, and every sob goes through the back. For the pistol it sits up again.
     */
    private Matrix4f body(float t) {
        if (rig.legs.isEmpty()) return new Matrix4f();
        float wail = ramp(t, Timeline.WAIL, 7) * (1 - ramp(t, Timeline.HIDE - 4, 9)), hide = ramp(t, Timeline.HIDE - 2, 9) * (1 - ramp(t, Timeline.REACH - 2, 10)), after = ramp(t, Timeline.REACH, 10) * (1 - ramp(t, Timeline.SHOT, 2));
        float sob = heave(t), a = (float) Math.toRadians(KNEEL), sunk = Math.max(0, rig.hips * (1 - (float) Math.cos(a)) - rig.thick * (float) Math.sin(a)) * kneeling(t);
        boolean straight = rig.pelvis != null && rig.waist == null;
        float lean = straight ? 0 : wail * (13 + 5 * sob) - hide * (40 - 15 * sob) - after * (7 - 3 * sob);
        float lift = (wail * .5F + hide) * sob * rig.hips * .07F, sway = straight ? 0 : 3.5F * wave(t, .37) * (wail + hide * .7F);
        Vector3f hip = bend;
        return new Matrix4f().translate(0, up * (lift - sunk), 0).translate(hip).rotate((float) Math.toRadians(lean), right).rotate((float) Math.toRadians(sway), forward).translate(-hip.x, -hip.y, -hip.z);
    }

    /** Where the trunk bends. */
    private final Vector3f bend = new Vector3f();

    private void moveBody(List<Runnable> undo) {
        if (rig.waist != null) rig.waist.space().transformPosition(bend.set(rig.waist.pivot));
        else bend.set(0, ground + up * rig.hips, 0);
        leaning = body(age);
        if (rig.legs.isEmpty()) return;
        for (Bone bone : rig.trunk) {
            undo.add(bone.save());
            carry(bone, leaning);
        }
        float sunk = leaning.transformPosition(new Vector3f(bend)).y - bend.y;
        if (rig.pelvis != null) {
            undo.add(rig.pelvis.save());
            carry(rig.pelvis, new Matrix4f().translation(0, sunk, 0));
            if (rig.waist != null) {
                undo.add(rig.waist.save());
                carry(rig.waist, new Matrix4f(leaning).translate(0, -sunk, 0));
            }
        }
        for (Rig.Limb leg : rig.legs) {
            undo.add(leg.bone.save());
            if (rig.pelvis == null || !Rig.isIn(leg.bone, rig.pelvis)) carry(leg.bone, new Matrix4f().translation(0, sunk, 0));
            // The feet go back, the knees a little apart.
            float side = Math.signum(leg.bone.space().transformPosition(new Vector3f(leg.bone.pivot)).dot(right));
            turn(leg.bone, right, -KNEEL * kneeling(age));
            turn(leg.bone, upward, side * 9 * kneeling(age));
        }
    }

    /** Moves a part, with all that hangs on it, as this matrix moves the space of the model. */
    private static void carry(Bone bone, Matrix4f by) {
        Matrix4f parent = parentSpace(bone), local = parent.invert(new Matrix4f()).mul(by).mul(parent), own = new Matrix4f();
        bone.apply(own);
        Vector3f joint = own.transformPosition(new Vector3f(bone.pivot)), moved = local.transformPosition(new Vector3f(joint)).sub(joint);
        bone.rotate(local.getNormalizedRotation(new Quaternionf()).mul(bone.rotation()));
        bone.move(moved.x, moved.y, moved.z);
    }

    /** It draws a breath, throws the head back and bawls, bows it into the hands, and the sobs jerk it all the while. */
    private void moveHead(float t) {
        float wail = ramp(t, Timeline.WAIL, 8) * (1 - ramp(t, Timeline.HIDE - 4, 10)), hide = ramp(t, Timeline.HIDE, 10) * (1 - ramp(t, Timeline.REACH - 4, 10));
        float gasp = ramp(t, Timeline.WAIL - 6, 6) * (1 - ramp(t, Timeline.WAIL, 5)), shot = ramp(t, Timeline.SHOT, 3), aimed = ramp(t, Timeline.RAISED, 6) * (1 - shot);
        float calm = !rig.headOnly ? 1 : rig.ownPivot ? .35F : 0;
        float pitch = wail * (33 + 11 * heave(t) + 2 * wave(t, 2.1)) - gasp * 8 - hide * (24 - 9 * heave(t)) - 6 * aimed;
        float yaw = wail * 15 * wave(t, .38) + hide * 6 * wave(t, .4);
        float roll = wail * 4 * wave(t, .17) + .7F * wave(t, 1.4) * aimed - shotSide * 42 * shot;
        Bone head = rig.head;
        turn(head, leaned(right), pitch * calm);
        turn(head, leaned(upward), yaw * calm);
        turn(head, leaned(forward), roll * calm);
        // Bawling pulls the head out long and lets it spring back.
        float pull = calm == 0 ? 0 : (wail + hide * .5F) * heave(t);
        Vector3f tall = new Vector3f(rig.above).absolute();
        head.stretch(1 - .06F * pull + .2F * pull * tall.x, 1 - .06F * pull + .2F * pull * tall.y, 1 - .06F * pull + .2F * pull * tall.z);
    }

    private static float wave(float t, double speed) { return (float) Math.sin(t * speed); }

    private Vector3f leaned(Vector3f axis) { return leaning.transformDirection(new Vector3f(axis)); }

    /** @param then what the body did between now and the moment that is meant */
    private Face read(Matrix4f then) {
        Matrix4f space = new Matrix4f(then).mul(rig.head.space());
        Vector3f size = new Vector3f(rig.face[3] - rig.face[0], rig.face[4] - rig.face[1], rig.face[5] - rig.face[2]), half = new Vector3f();
        for (int i = 0; i < 3; i++) half.setComponent(i, space.transformDirection(new Vector3f().setComponent(i, size.get(i) / 2)).length());
        Vector3f front = space.transformDirection(new Vector3f(rig.ahead)).normalize(), brow = space.transformDirection(new Vector3f(rig.above));
        brow.sub(new Vector3f(front).mul(brow.dot(front))).normalize();
        return new Face(space.transformPosition(center(rig.face)), half, new Vector3f[] {space.transformPosition(new Vector3f(rig.eyes[0])), space.transformPosition(new Vector3f(rig.eyes[1]))}, front, brow);
    }

    private Face faceAt(float t) {
        if (rig == null) return new Face(middle, half, eyes, front, brow);
        Runnable back = rig.head.save();
        rest.run();
        moveHead(t);
        Face face = read(body(t).mul(leaning.invert(new Matrix4f())));
        back.run();
        return face;
    }

    private static Vector3f center(float[] b) { return new Vector3f((b[0] + b[3]) / 2, (b[1] + b[4]) / 2, (b[2] + b[5]) / 2); }

    /** Turns the part about an axis of the model, whatever its parents are doing. */
    private static void turn(Bone bone, Vector3f axis, float degrees) {
        if (Math.abs(degrees) < .01F) return;
        Vector3f a = parentSpace(bone).invert().transformDirection(new Vector3f(axis)).normalize();
        bone.rotate(new Quaternionf().rotationAxis((float) Math.toRadians(degrees), a).mul(bone.rotation()));
    }

    private static Matrix4f parentSpace(Bone bone) { return bone.parent == null ? new Matrix4f() : bone.parent.space(); }

    private void pose(Rig.Limb limb, float side, float wail, float hide, boolean holdsPistol) {
        Vector3f out = new Vector3f(right).mul(side), joint = limb.bone.space().transformPosition(new Vector3f(limb.bone.pivot));
        float length = length(limb);
        float[] stretch = {1};
        if (limb.isArm) {
            // The hands come up shaking with the sobs, then go over the eyes.
            Vector3f air = new Vector3f(joint).add(mix(out, .5F, upward, .8F + .15F * heave(age), forward, .12F + .1F * sin(.9 + side * .1)).mul(length));
            aim(limb, air, wail * .9F, false, stretch);
            // Rubs its eyes with its fists, round and round, like a child.
            float round = age * .95F + (side > 0 ? 0 : (float) Math.PI);
            Vector3f palm = new Vector3f(middle).add(mix(out, half.x * (.5F + .3F * (float) Math.cos(round)), upward, half.y * (.05F + .28F * (float) Math.sin(round)), forward, half.z + half.x * .14F));
            aim(limb, palm, hide, true, stretch);
        }
        if (!holdsPistol) {
            if (limb.isArm) aim(limb, hanging(joint, length, out, .12F, .08F), at(Timeline.REACH, 10), false, stretch);
            return;
        }
        Vector3f hip = hanging(joint, length, out, .25F, -.3F);
        if (limb.isArm) aim(limb, hip, at(Timeline.REACH, 6) * (1 - at(Timeline.DRAW + 1, 6)), false, stretch);
        // Up in front of the body, as an arm goes, and from there to the temple.
        float raised = at(Timeline.RAISED - 9, 9) * (1 - at(Timeline.SHOT + 2, 7));
        aim(limb, new Vector3f(joint).add(mix(out, .3F, upward, -.05F, forward, .95F).mul(length)), at(Timeline.DRAW + 1, 8) * (1 - raised), false, stretch);
        aim(limb, hold(side, joint, length, limb.aloof).hand, raised, true, stretch);
        aim(limb, hanging(joint, length, out, .3F, .1F), at(Timeline.SHOT + 2, 7), false, stretch);
    }

    /** Down along the body, and where the arm is too long for that, out over the floor. */
    private Vector3f hanging(Vector3f joint, float length, Vector3f out, float aside, float ahead) {
        float room = Math.max(0, (joint.y - ground) * up / length - .08F);
        if (room >= 1) return new Vector3f(joint).add(mix(out, aside, upward, -1, forward, ahead).mul(length));
        float flat = (float) Math.sqrt(1 - room * room);
        return new Vector3f(joint).add(mix(out, flat * .8F, upward, -room, forward, flat * .6F).mul(length));
    }

    private static Vector3f mix(Vector3f a, float x, Vector3f b, float y, Vector3f c, float z) { return new Vector3f(a).mul(x).add(new Vector3f(b).mul(y)).add(new Vector3f(c).mul(z)); }

    private float length(Rig.Limb limb) { return parentSpace(limb.bone).transformDirection(new Vector3f(limb.tip).sub(limb.bone.pivot)).length(); }

    /** Points the limb at a place, and makes it as long as it has to be if asked to. */
    private void aim(Rig.Limb limb, Vector3f target, float weight, boolean exactly, float[] stretch) {
        if (weight <= 0) return;
        Bone bone = limb.bone;
        Matrix4f parent = parentSpace(bone);
        Vector3f way = new Vector3f(target).sub(bone.space().transformPosition(new Vector3f(bone.pivot)));
        float distance = way.length();
        if (distance < 1e-4F) return;
        Vector3f wanted = parent.invert(new Matrix4f()).transformDirection(way).normalize();
        Quaternionf now = bone.rotation();
        Vector3f along = new Vector3f(limb.tip).sub(bone.pivot).normalize();
        Quaternionf there = new Quaternionf().rotationTo(now.transform(new Vector3f(along)), wanted).mul(now);
        bone.rotate(now.slerp(there, weight, new Quaternionf()));
        float fit = exactly ? Math.max(limb.aloof ? .6F : .25F, Math.min(3, distance / length(limb))) : 1;
        stretch[0] += (fit - stretch[0]) * weight;
        float s = stretch[0];
        bone.stretch(1 + (s - 1) * Math.abs(along.x), 1 + (s - 1) * Math.abs(along.y), 1 + (s - 1) * Math.abs(along.z));
    }

    // ---- what it holds and sheds ------------------------------------------------------------------------------

    /** Half the width of the head as far as sizes go: neither horns nor a head that is all of the body make a giant pistol. */
    private float width() { return Math.min(half.x, Math.min(half.y * 1.35F, Math.max(.12F, Rig.tall * .24F))); }

    /** One pixel of the pistol, in blocks. */
    private float pixel() { return Math.max(.2F, Math.min(3.2F, width() * 1.75F)) / Pistol.LENGTH; }

    /** The pistol at the head: where the hand is then, where the barrel points and which way is up for it. */
    private record Hold(Vector3f hand, Vector3f barrel, Vector3f top) {}

    /**
     * The barrel is level and goes straight into the temple. An arm has no elbow here, so for one that is too long to end
     * right beside the head the hand moves a little to the front.
     */
    private Hold hold(float side, Vector3f joint, float length, boolean aloof) {
        float px = pixel(), tremble = at(Timeline.RAISED, 4) * (1 - at(Timeline.SHOT, 1)) * px * .25F;
        Vector3f wobble = mix(upward, tremble * sin(1.3), forward, tremble * sin(.9), right, 0);
        if (crowded) {
            Vector3f back = new Vector3f(forward).negate(), down = new Vector3f(upward).negate();
            Vector3f crown = new Vector3f(middle).add(new Vector3f(upward).mul(half.y + px)).add(wobble);
            return new Hold(grip(crown, down, back, px), down, back);
        }
        Vector3f temple = new Vector3f(middle).add(mix(right, side * (half.x + px), upward, half.y * .15F, forward, half.z * .1F)).add(wobble);
        Hold best = null;
        for (int degrees = 0; degrees <= 25; degrees += 5) {
            float a = (float) Math.toRadians(degrees);
            Vector3f barrel = mix(right, -side * (float) Math.cos(a), forward, -(float) Math.sin(a), upward, 0).normalize();
            best = new Hold(grip(temple, barrel, upward, px), barrel, new Vector3f(upward));
            if (best.hand.distance(joint) >= length * .85F) break;
        }
        // Such an arm cannot be made short; the pistol keeps its distance instead, still pointed at the temple.
        for (int i = 0; aloof && i < 40 && best.hand.distance(joint) < length * .62F; i++) best.hand.sub(new Vector3f(best.barrel).mul(length * .03F));
        return best;
    }

    private static Vector3f grip(Vector3f muzzle, Vector3f barrel, Vector3f top, float px) {
        return new Vector3f(muzzle).sub(new Vector3f(barrel).mul(Pistol.REACH * px)).sub(new Vector3f(top).mul(Pistol.BORE * px));
    }

    private static Quaternionf facing(Vector3f barrel, Vector3f top) {
        Vector3f across = new Vector3f(barrel).cross(top).normalize();
        return new Quaternionf().setFromNormalized(new org.joml.Matrix3f(barrel, top, across));
    }

    private void props(Rig.Limb limb) {
        if (age < Timeline.SHOT) tears();
        bubble();
        if (age < Timeline.DRAW - 7) return;
        float px = pixel(), out = at(Timeline.DRAW, 3), limp = limb == null ? 0 : at(Timeline.SHOT + 2, 7);
        // Until it is up, and after the arm has fallen, the pistol goes on in the line of the arm.
        float aimed = at(Timeline.RAISED - 10, 10) * (1 - limp);
        Vector3f hand, along;
        Hold hold;
        if (limb != null) {
            Matrix4f space = limb.bone.space();
            hand = space.transformPosition(new Vector3f(limb.tip));
            Vector3f joint = space.transformPosition(new Vector3f(limb.bone.pivot));
            along = new Vector3f(hand).sub(joint).normalize();
            hold = hold(crowded || new Vector3f(joint).sub(middle).dot(right) >= 0 ? 1 : -1, joint, length(limb), limb.aloof);
        } else {
            // Nothing to hold it with: the pistol comes by itself, looks at the monster and does it.
            hold = hold(1, middle, 0, false);
            float bob = half.y * .05F * sin(.5) * (1 - aimed), since = Math.max(0, age - Timeline.SHOT), kicked = 1 - (float) Math.exp(-since / 2);
            hand = new Vector3f(hold.hand).add(mix(right, half.x * .7F, upward, -half.y * .5F, forward, half.z * .5F).mul(1 - aimed)).add(new Vector3f(upward).mul(bob));
            hand.add(mix(right, px * 9 * kicked, upward, px * (5 * kicked - .16F * since * since), forward, 0));
            along = mix(upward, .75F, forward, .55F, right, -.35F).normalize();
            out = Math.min(1, at(Timeline.DRAW, 5)) * (1 + .3F * (float) Math.sin(at(Timeline.DRAW, 5) * Math.PI)) * (1 - at(Timeline.SHOT + 10, 8));
        }
        Vector3f top = new Vector3f(forward).sub(new Vector3f(along).mul(along.dot(forward)));
        if (top.length() < .35F) top = new Vector3f(upward).sub(new Vector3f(along).mul(along.dot(upward)));
        top.normalize();
        Quaternionf turned = facing(along, top).slerp(facing(hold.barrel, hold.top), aimed);
        // The palm is a little inside the end of the arm. Muzzle flash, smoke and the case stay where the shot was fired.
        Matrix4f place = new Matrix4f().translation(hand).rotate(turned);
        float since = age - Timeline.SHOT, kick = since < 0 ? 0 : (float) Math.exp(-since / 3) * Math.min(1, since * 2 + .3F);
        Matrix4f gun = new Matrix4f(place).scale(px).rotateZ(.7F * kick + (limb == null && since > 0 ? .16F * since : 0)).scale(Math.max(.01F, out));
        float hammer = at(Timeline.COCK, 3) * (since < 0 ? 1 : 0);
        if (out > 0) Pistol.draw(mesh, gun, since < 0 ? 0 : Math.max(0, 1 - Math.abs(since - 1) / 2), hammer, at(Timeline.SHOT - 5, 5) * (1 - at(Timeline.SHOT + 3, 3)));
        if (since >= 0) blast(new Matrix4f(place).scale(px).translate(Pistol.REACH, Pistol.BORE, 0), since);
    }

    private void blast(Matrix4f muzzle, float since) {
        if (since < 2.5F) {
            float s = 1 + since * .4F;
            for (int i = 0; i < 4; i++) {
                Matrix4f ray = new Matrix4f(muzzle).rotateX(i * .785F).scale(s);
                mesh.box(ray, -2, -9, -1.1F, 4, 9, 1.1F, Mesh.FLASH, 0xF0FFFFFF, true);
            }
            mesh.box(new Matrix4f(muzzle).scale(s), -4, -3.4F, -3.4F, 6, 3.4F, 3.4F, Mesh.GLOVE, 0xFFFFFFFF, true);
        }
        if (since < 24) for (int i = 0; i < 9; i++) {
            float born = i * .5F, t = since - born;
            if (t <= 0) continue;
            float a = i * 2.4F, r = 2 + t * .9F, size = Math.min(6, 2 + t * .7F);
            Matrix4f puff = new Matrix4f(muzzle).translate(-3 - t * .6F, (float) Math.sin(a) * r + t * .8F, (float) Math.cos(a) * r).rotateXYZ(a + t * .06F, a * 2, t * .05F);
            int alpha = (int) (200 * Math.max(0, 1 - t / 20));
            if (alpha > 8) mesh.box(puff, -size / 2, -size / 2, -size / 2, size / 2, size / 2, size / 2, Mesh.SMOKE, alpha << 24 | 0xFFFFFF, false);
        }
        if (since < 12) {
            Matrix4f shell = new Matrix4f(muzzle).translate(-13 - since * 1.2F, 2 + since * 3 - since * since * .42F, -4 - since * 2.2F).rotateZ(since * 1.3F).rotateY(since * .7F);
            mesh.box(shell, -1.8F, -.8F, -.8F, 1.8F, .8F, .8F, Mesh.BRASS);
        }
    }

    // Tears as Ghibli draws them: no streams. Each one is fat and heavy, wells up on the lid until it cannot hold on,
    // slides down the cheek by fits and starts, hangs from the chin, lets go, and bursts on the ground.

    private static final float SWELL = 9, SLIDE = 9, HANG = 4, SPLASH = 8, GRAVITY = .06F;
    /** When in a pair of sobs the tears are shaken loose. */
    private static final float[] SHAKEN = {3, 11};

    private void tears() {
        float size = width() * .25F;
        for (int i = 0; i < 2; i++) {
            boolean wet = false;
            for (int n = 0; n < 8; n++) {
                float loose = Timeline.WAIL + 17 * (n / 2) + SHAKEN[n % 2] + i * 2.6F;
                // It has cried itself out: from here on one tear at a time.
                if (loose > Timeline.REACH + 6 && n % 2 != i) continue;
                float t = age - loose, r = size * (.82F + .36F * ((n * 5 + i * 3) % 7) / 6F);
                if (t < -SWELL) continue;
                if (!wet && t > 0) {
                    wet = true;
                    film(i, r * .5F, Math.min(1, slid(Math.min(1, t / SLIDE))));
                }
                tear(i, n, t, loose, r);
            }
        }
    }

    /** How far down the cheek: a quick slip, a stop to gather, and away. */
    private static float slid(float u) { return u < .3F ? .42F * (1 - (1 - u / .3F) * (1 - u / .3F)) : u < .55F ? .42F + .05F * (u - .3F) / .25F : .47F + .53F * ((u - .55F) / .45F) * ((u - .55F) / .45F); }

    private Vector3f onCheek(Face face, int i, float down, float r) {
        float high = Math.max(.1F, (face.eyes[0].y - ground) * up), lid = face.half.y * .1F, cheek = Math.min(high, face.half.y * .95F);
        return new Vector3f(face.eyes[i]).add(mix(face.brow, -lid - Math.max(cheek - lid, cheek * .3F) * down, face.front, r * .45F, right, 0));
    }

    private void tear(int i, int n, float t, float loose, float r) {
        Face now = new Face(middle, half, eyes, front, brow);
        if (t < 0) {
            float g = 1 + t / SWELL, full = ramp(g, 0, 1), about = Math.max(0, g - .75F) * 4;
            float quiver = .1F * full * sin(2.4 + n * .13);
            blob(onCheek(now, i, 0, r).add(new Vector3f(brow).mul(-r * .5F * full)), brow, front, r * (.2F + .8F * full), 1 - quiver - .08F * about, .8F + quiver + .25F * about, .35F * full);
            return;
        }
        if (t < SLIDE) {
            float u = t / SLIDE, speed = (slid(Math.min(1, u + .05F)) - slid(Math.max(0, u - .05F))) * 5;
            Vector3f at = onCheek(now, i, slid(u), r).add(new Vector3f(brow).mul(-r * .5F));
            blob(at, brow, front, r, 1 - .16F * speed, 1 + .1F * speed, .4F + 1.1F * speed);
            return;
        }
        t -= SLIDE;
        if (t < HANG) {
            float u = t / HANG;
            blob(onCheek(now, i, 1, r).add(new Vector3f(upward).mul(-r * (.5F + .8F * u * u))), upward, forward, r, 1.12F - .27F * u, .9F + .15F * u, .1F + .9F * u);
            return;
        }
        t -= HANG;
        // It leaves the face where the face was then.
        Vector3f from = onCheek(faceAt(loose + SLIDE + HANG), i, 1, r).add(new Vector3f(upward).mul(-r * 1.3F));
        float falls = Math.max(.02F, (from.y - ground) * up), lands = (float) Math.sqrt(2 * falls / GRAVITY);
        if (t < lands) {
            blob(from.add(new Vector3f(upward).mul(-GRAVITY * t * t / 2)), upward, forward, r, .92F, 1, Math.max(.25F, 1 - t * .25F));
            return;
        }
        t -= lands;
        Vector3f floor = new Vector3f(from.x, ground, from.z);
        float dries = 1 - ramp(t, 26, 24), spread = r * (1.1F + 1.3F * ramp(t, 0, 5)), lift = up * (.003F + .0011F * (n % 6) + .0005F * i);
        if (dries > 0) mesh.liquid(new Matrix4f().translation(floor.x, ground + lift, floor.z).rotateY(n * 1.3F).scale(spread, .0015F, spread * .8F), 9, 2, 0, 0, (int) (0x68 * dries) << 24 | 0x7CB4EC, (int) (0x68 * dries) << 24 | 0x9CCBF4, false);
        if (t >= SPLASH) return;
        // A crown of small drops, thrown up and out.
        float left = 1 - t / SPLASH;
        for (int k = 0; k < 6; k++) {
            float a = k * 1.047F + n, thrown = .075F + .02F * (k % 3), away = r * 1.1F + t * (.028F + .009F * (k % 2)), height = thrown * 2.4F * t - GRAVITY * t * t / 2;
            if (height < 0) continue;
            Vector3f at = new Vector3f(floor).add((float) Math.cos(a) * away, up * (height * Math.min(1, r / .06F) + r * .3F), (float) Math.sin(a) * away);
            float s = r * .38F * (.4F + .6F * left);
            mesh.liquid(new Matrix4f().translation(at).scale(s), 6, 4, 0, 0, DEEP, TEAR, false);
        }
    }

    /** The wet track the first tear leaves on the cheek. */
    private void film(int i, float wide, float down) {
        Vector3f from = onCheek(new Face(middle, half, eyes, front, brow), i, 0, 0), to = onCheek(new Face(middle, half, eyes, front, brow), i, down, 0);
        Vector3f aside = new Vector3f(brow).cross(front).normalize();
        Matrix4f at = new Matrix4f(aside.x, aside.y, aside.z, 0, brow.x, brow.y, brow.z, 0, front.x, front.y, front.z, 0, to.x, to.y, to.z, 1);
        mesh.box(at, -wide, 0, -wide * .2F, wide, from.distance(to), wide * .14F, Mesh.FOAM, 0x70A4D4FF, false);
    }

    /** A drop, dark below and pale above, with a glint. The faster it goes, the longer and sharper its upper end. */
    private void blob(Vector3f middle, Vector3f top, Vector3f face, float r, float wide, float tall, float speed) {
        if (r < .002F) return;
        Matrix4f at = frame(middle, top, face).scale(r * wide, r * tall, r * wide);
        mesh.liquid(at, 10, 9, Math.min(1, speed), speed, DEEP, TEAR, false);
        glint(at, -.34F, .36F, .22F);
    }

    private void glint(Matrix4f at, float x, float y, float size) {
        float z = (float) Math.sqrt(Math.max(0, 1 - x * x - y * y));
        mesh.liquid(new Matrix4f(at).translate(x, y, z * .96F).scale(size, size * 1.3F, size * .4F), 6, 4, 0, 0, 0xF8FFFFFF, 0xF8FFFFFF, true);
    }

    private static Matrix4f frame(Vector3f middle, Vector3f top, Vector3f face) {
        Vector3f y = new Vector3f(top).normalize(), z = new Vector3f(face).sub(new Vector3f(y).mul(y.dot(face))).normalize(), x = new Vector3f(y).cross(z);
        return new Matrix4f(x.x, x.y, x.z, 0, y.x, y.y, y.z, 0, z.x, z.y, z.z, 0, middle.x, middle.y, middle.z, 1);
    }

    /** The bubble from the nose, as in a cartoon from Japan: it breathes in and out until the click of the pistol bursts it. */
    private void bubble() {
        float since = age - Timeline.COCK, full = width() * .62F;
        if (age < Timeline.REACH + 2 || since > 6) return;
        float breath = at(Timeline.REACH + 2, 8) * (.76F + .24F * sin(.62)), r = full * (since < 0 ? breath : 1);
        Vector3f aside = new Vector3f(brow).cross(front).normalize();
        Vector3f nose = new Vector3f(eyes[0]).add(eyes[1]).mul(.5F).add(mix(brow, -half.y * .42F, aside, half.x * .1F, front, 0));
        Vector3f at = new Vector3f(nose).add(mix(front, r * .9F, brow, -r * .25F, aside, r * .3F));
        if (since < 0) {
            Matrix4f ball = frame(at, brow, front).scale(r);
            mesh.liquid(ball, 14, 10, 0, 0, SNOT, 0x60E8FFF0, false);
            glint(ball, -.4F, .42F, .17F);
            glint(ball, .45F, -.4F, .08F);
            return;
        }
        for (int k = 0; k < 8; k++) {
            float a = k * .785F, far = r * (.9F + since * .22F), s = full * .13F * (1 - since / 7);
            Vector3f p = new Vector3f(at).add(mix(aside, (float) Math.cos(a) * far, brow, (float) Math.sin(a) * far, front, r * .2F * (k % 3))).add(new Vector3f(upward).mul(-.012F * since * since));
            mesh.liquid(new Matrix4f().translation(p).scale(s), 6, 4, 0, 0, 0xC0B4E8C4, 0xC0E0FFE8, false);
        }
    }
}
