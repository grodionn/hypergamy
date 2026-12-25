package dev.hypergamy.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Finds the head, the eyes and the arms in a model it has never seen, by the names and shapes of its parts. */
public final class Rig {
    private static final Pattern NOT_BODY = Pattern.compile("weapon|sword|axe|item|(^|_)bow|shield|staff|hammer|gun|scythe|spear|trident|blade|armou?r|cape|cloak|"
            + "chain|locator|particle|effect|glow|swarm|charm|hitbox|slash|trail");
    private static final Pattern NOT_HEAD = Pattern.compile("wear|band|phone|gear|over|fore|less|_top|hat|_hair|hood|joint|pivot|_layer|spike|armou?r");
    private static final String SIDE = "(r|l|right|left|upper|lower|front|main|big|first|second)?";
    private static final Pattern ARM = Pattern.compile("(^|_)" + SIDE + "_?(arm|hand|claw|pincer|fist|bicep|shoulder)" + SIDE + "\\d*(_|$)");
    /** Mods write it in every way there is: rightarm2, armfrontl, bone_arm_r_upper, forearm. */
    private static final Pattern ALSO_ARM = Pattern.compile("(?<!sw|al|ch|h|w|f)arm(?!or|our|ad|a_|ature)|forearm|elbow|wrist");
    private static final Pattern LEG = Pattern.compile("(^|_|right|left|front|back|hind|lower|upper|[rl])(leg|thigh)s?(?!g|end)");
    private static final Pattern ARMS = Pattern.compile("(^|_)(arms|hands)(_|$)");
    private static final Pattern RIGHT = Pattern.compile("right|(^|_)r(_|$)|(^|_)r(arm|leg|hand|f)|(arm|leg|hand)_?r(_|$)");
    private static final Pattern LEFT = Pattern.compile("left|(^|_)l(_|$)|(^|_)l(arm|leg|hand|f)(_|$)|(arm|leg|hand)_?l(_|$)");

    /** An arm, or whatever will do for one. */
    public static final class Limb {
        final Bone bone;
        /** The hand, in the bone's space. */
        final Vector3f tip;
        final boolean isArm;
        /** It hangs well away from its joint, as an iron golem's does, and would come off the body if it were made short. */
        boolean aloof;

        Limb(Bone bone, Vector3f tip, boolean isArm) {
            this.bone = bone;
            this.tip = tip;
            this.isArm = isArm;
        }
    }

    final List<Bone> roots;
    /** +1 where y points up in the model's space, -1 where it points down. */
    final float up;
    final float ground;
    Bone head;
    /** The head is all there is: slimes, ghasts, eyeballs. */
    boolean headOnly;
    /** It turns about a point of its own; otherwise it would swing about like a bell. */
    boolean ownPivot = true;
    /** How far above the middle of the face the eyes are, in heights of the face. */
    private float eyesUp = .02F;
    /** min and max corner in the head's space. */
    float[] face;
    final Vector3f[] eyes = new Vector3f[2];
    /** Where the face looks and where its forehead is, in the head's space. */
    Vector3f ahead, above;
    /** null: nothing that could reach the head, the actor grows an arm. */
    Limb arm, other;
    /** Other heads stand on both sides of this one, so the pistol comes from above. */
    boolean crowded;
    /** Crossed arms drawn as one part, as illagers have; hidden while the real ones are needed. */
    Bone crossed;

    public Rig(List<Bone> roots, float up, float ground) {
        this.roots = roots;
        this.up = up;
        this.ground = ground;
        List<Bone> all = new ArrayList<>();
        for (Bone root : roots) root.all(all);
        findHead(all);
        for (Bone bone : all) {
            if (bone.name.equals("lid") && !bone.boxes.isEmpty()) {
                head = bone;
                face = faceOf(bone);
                headOnly = true;
            } else if (bone.name.equals("right_head") && head != null && head.name.equals("center_head")) crowded = true;
        }
        if (head == null) return;
        findEyes();
        findArms(all);
        findBody(all);
        if (arm == null) remember(all);
    }

    public boolean usable() { return head != null; }

    public String describe() {
        if (head == null) return "nothing found";
        return "head=" + head.name + (headOnly ? "(only)" : "") + " arm=" + (arm == null ? "grown" : arm.bone.name) + " other=" + (other == null ? "-" : other.bone.name) + " legs=" + legs.size() + (pelvis == null ? "" : " pelvis=" + pelvis.name + " waist=" + (waist == null ? "-" : waist.name)) + (arm == null ? " parts=" + names : "");
    }

    private String names = "";

    private void remember(List<Bone> all) {
        StringBuilder s = new StringBuilder();
        for (Bone bone : all) if (s.length() < 900) s.append(bone.name).append(' ');
        names = s.toString();
    }

    static Vector3f up(Rig rig) { return new Vector3f(0, rig.up, 0); }

    // ---- head -------------------------------------------------------------------------------------------------

    private static final Pattern HEADLIKE = Pattern.compile("(^|_)(face|cranium|kopf|cabeza|cabeca|testa|tete|visage|mask)(_|\\d|$)");
    private static final Pattern ON_HEAD = Pattern.compile("(^|_)(eyes?|eyeballs?|jaw|mouth|beak|snout|muzzle|nose)(_|\\d|$)");
    /** Where the eyes of the monster being read are, as a part of its height. */
    static float level = .85F;
    /** And how tall it is, in blocks. */
    static float tall = 2;

    /** @return the box in the space of the whole model */
    private static float[] placed(Bone bone, float[] box) { return transformed(box, bone.space()); }

    private void findHead(List<Bone> all) {
        List<float[]> body = new ArrayList<>();
        List<Bone> owners = new ArrayList<>();
        for (Bone bone : all) {
            if (bone.boxes.isEmpty() || !bone.shown() || NOT_BODY.matcher(bone.name).find()) continue;
            for (float[] box : bone.boxes) {
                body.add(placed(bone, box));
                owners.add(bone);
            }
        }
        if (body.isEmpty()) return;
        float[] whole = union(body);
        float tall = Math.max(.01F, whole[4] - whole[1]), deep = Math.max(.01F, whole[5] - whole[2]);
        double best = 0;
        for (Bone bone : all) {
            String n = bone.name;
            boolean named = n.contains("head") || n.contains("skull"), like = HEADLIKE.matcher(n).find(), part = ON_HEAD.matcher(n).find();
            if (!named && !like && !part || NOT_HEAD.matcher(n).find()) continue;
            float[] box = faceOf(bone);
            if (box == null) continue;
            double score = n.equals("head") || n.equals("center_head") ? 8 : n.matches("(main_|h_|bone_)?(head|skull)_?\\d*") ? 6 : named || like ? 4 : 2.5;
            if (bone.boxes.isEmpty()) score -= .5;
            if (!bone.shown()) score -= 6;
            // An eye or a mouth beside the body is not what the head turns with.
            if (part && !named && !like && placed(bone, box)[3] - placed(bone, box)[0] < .45F * (whole[3] - whole[0])) continue;
            // A part called a head at the tail end or at the feet is something else: a trophy, a victim, a second mouth.
            float[] at = placed(bone, box);
            float y = ((at[1] + at[4]) / 2 - whole[1]) / tall, height = up > 0 ? y : 1 - y, back = ((at[2] + at[5]) / 2 - whole[2]) / deep;
            score -= 4 * Math.max(0, Math.abs(height - level) - .2) + 3 * Math.max(0, back - .6);
            score += Math.min(.5, volume(box));
            if (score > best) {
                best = score;
                head = bone;
                face = box;
            }
        }
        if (head != null) return;
        headOnly = true;
        // Nothing is called a head: the face is on the front of the body, as high as the game says the eyes are.
        float eye = up > 0 ? whole[1] + tall * level : whole[4] - tall * level, wide = whole[3] - whole[0];
        double nearest = Double.MAX_VALUE;
        float[] front = null;
        for (int i = 0; i < body.size(); i++) {
            float[] box = body.get(i);
            if (volume(box) <= 0) continue;
            float off = Math.max(0, Math.max(box[1] - eye, eye - box[4])), aside = Math.max(0, Math.max(box[0], -box[3]));
            double distance = off * 4 + aside * 3 + (box[2] - whole[2]) + (box[3] - box[0] < wide * .12F ? .5 * deep + .1 : 0);
            if (distance >= nearest) continue;
            nearest = distance;
            front = box;
            head = owners.get(i);
        }
        if (head == null) return;
        Vector3f pivot = head.space().transformPosition(new Vector3f(head.pivot));
        ownPivot = pivot.y >= front[1] - .02F && pivot.y <= front[4] + .02F;
        // A slime or a ghast is a head from side to side.
        float a = front[3] - front[0], b = front[4] - front[1], c = front[5] - front[2];
        boolean slices = head.name.startsWith("cube") && body.size() > 1;
        if (slices || Math.min(a, Math.min(b, c)) > .7F * Math.max(a, Math.max(b, c)) && volume(front) > .3 * volume(whole)) {
            float[] ball = slices ? whole.clone() : front.clone();
            // The slime shown through its own jelly: what it sheds belongs outside.
            if (head.name.equals("cube")) for (int i = 0; i < 3; i++) {
                float more = (ball[i + 3] - ball[i]) * .18F;
                ball[i] -= more;
                ball[i + 3] += more;
            }
            eyesUp = .13F;
            face = transformed(ball, head.space().invert());
            return;
        }
        float r = Math.max(.06F, Math.min((front[3] - front[0]) / 2, Math.min(tall * .2F, Math.max(front[5] - front[2], .12F) / 2)));
        float x = (front[0] + front[3]) / 2, y = Math.max(front[1], Math.min(front[4], eye));
        face = transformed(new float[] {x - r, y - r, front[2], x + r, y + r, front[2] + 2 * r}, head.space().invert());
    }

    private static float[] faceOf(Bone bone) {
        List<float[]> boxes = new ArrayList<>(bone.boxes);
        if (boxes.isEmpty()) for (Bone child : bone.children) if (!NOT_BODY.matcher(child.name).find()) collect(child, new Matrix4f(), boxes);
        if (boxes.isEmpty()) return null;
        // One antler or ear is on one side; the head is in the middle.
        List<float[]> central = boxes.stream().filter(b -> b[0] < -.02F && b[3] > .02F).toList();
        if (!central.isEmpty()) boxes = central;
        // Antlers, ears and hair are flat; the head itself is not.
        List<float[]> solid = boxes.stream().filter(b -> Math.min(b[3] - b[0], Math.min(b[4] - b[1], b[5] - b[2])) > .22F * Math.max(b[3] - b[0], Math.max(b[4] - b[1], b[5] - b[2]))).toList();
        if (!solid.isEmpty()) boxes = solid;
        float[] all = union(boxes), biggest = boxes.stream().max(Comparator.comparingDouble(Rig::volume)).get();
        return volume(biggest) >= volume(all) * 0.4 || volume(all) == 0 ? biggest : all;
    }

    private void findEyes() {
        List<Bone> inHead = new ArrayList<>();
        head.all(inHead);
        float w = face[3] - face[0], h = face[4] - face[1];
        Matrix4f toLocal = head.space().invert();
        Vector3f center = new Vector3f((face[0] + face[3]) / 2, (face[1] + face[4]) / 2, (face[2] + face[5]) / 2), none = new Vector3f();
        Vector3f ahead = side(toLocal, new Vector3f(0, 0, -1), new Vector3f(0, 0, -1), none), above = side(toLocal, up(this), up(this), ahead);
        this.ahead = ahead;
        this.above = above;
        Vector3f aside = new Vector3f(1, 1, 1).sub(new Vector3f(ahead).absolute()).sub(new Vector3f(above).absolute());
        if (toLocal.transformDirection(new Vector3f(1, 0, 0)).dot(aside) < 0) aside.negate();
        for (Bone bone : inHead) {
            if (!bone.name.matches("((right|left|r|l)_?eye(ball)?s?|eye(ball)?s?_?(right|left|r|l|\\d))")) continue;
            List<float[]> boxes = new ArrayList<>();
            collect(bone, bone == head ? new Matrix4f() : null, boxes);
            if (boxes.isEmpty()) continue;
            float[] b = union(boxes);
            Matrix4f toHead = head.space().invert().mul(bone.space());
            Vector3f at = toHead.transformPosition(new Vector3f((b[0] + b[3]) / 2, (b[1] + b[4]) / 2, b[2]));
            // Eyes that a model keeps somewhere else until it needs them are no eyes.
            if (at.x < face[0] - w * .2F || at.x > face[3] + w * .2F || at.y < face[1] - h * .3F || at.y > face[4] + h * .3F) continue;
            if (new Vector3f(at).sub(center).dot(ahead) < 0) continue;
            eyes[new Vector3f(at).sub(center).dot(aside) < 0 ? 0 : 1] = at;
        }
        if (eyes[0] != null && eyes[1] != null) return;
        for (int i = 0; i < 2; i++) {
            eyes[i] = new Vector3f(center).add(new Vector3f(ahead).mul(size(ahead) / 2)).add(new Vector3f(above).mul(size(above) * eyesUp))
                    .add(new Vector3f(aside).mul((i == 0 ? -1 : 1) * Math.min(size(aside) * .24F, size(above) * .4F)));
        }
    }

    private float size(Vector3f axis) { return Math.abs(axis.x) * (face[3] - face[0]) + Math.abs(axis.y) * (face[4] - face[1]) + Math.abs(axis.z) * (face[5] - face[2]); }

    /** The side of the head that looks this way. Its own side unless the head is kept turned over; a glance aside is no reason. */
    private static Vector3f side(Matrix4f toHead, Vector3f way, Vector3f own, Vector3f taken) {
        Vector3f local = toHead.transformDirection(new Vector3f(way)).normalize();
        if (local.dot(own) > .35F && Math.abs(own.dot(taken)) < .5F) return own;
        int axis = -1;
        for (int i = 0; i < 3; i++) if (Math.abs(taken.get(i)) < .5F && (axis < 0 || Math.abs(local.get(i)) > Math.abs(local.get(axis)))) axis = i;
        return new Vector3f().setComponent(axis, local.get(axis) < 0 ? -1 : 1);
    }

    // ---- arms -------------------------------------------------------------------------------------------------

    private void findArms(List<Bone> all) {
        List<Bone> arms = new ArrayList<>();
        for (Bone bone : all) {
            if (bone == head || isIn(bone, head) && !headOnly || isIn(head, bone) || NOT_BODY.matcher(bone.name).find()) continue;
            if (ARMS.matcher(bone.name).find()) {
                if (!bone.boxes.isEmpty()) crossed = bone;
            } else if (ARM.matcher(bone.name).find() || ALSO_ARM.matcher(bone.name).find()) arms.add(bone);
        }
        // Only a real arm will do; whoever has none grows one. No legs, wings or tentacles.
        pick(arms, true, 4.5F);
    }

    /** Takes the best of these, unless even that one is far too short to reach the head. */
    private boolean pick(List<Bone> named, boolean isArm, float stretch) {
        Vector3f middle = head.space().transformPosition(new Vector3f((face[0] + face[3]) / 2, (face[1] + face[4]) / 2, (face[2] + face[5]) / 2));
        Limb best = null, second = null;
        double bestScore = Double.MAX_VALUE;
        List<Limb> limbs = new ArrayList<>();
        for (Bone bone : named) {
            if (named.stream().anyMatch(b -> b != bone && isIn(bone, b))) continue;
            Limb limb = limb(bone, isArm);
            if (limb != null) limbs.add(limb);
        }
        for (Limb limb : limbs) {
            double score = score(limb, middle);
            if (score < bestScore) {
                bestScore = score;
                best = limb;
            }
        }
        if (best == null || reach(best, middle) > stretch) return false;
        float side = root(best).x - middle.x;
        double secondScore = Double.MAX_VALUE;
        for (Limb limb : limbs) {
            if (limb == best || (root(limb).x - middle.x) * side > 0) continue;
            double score = score(limb, middle) - (RIGHT.matcher(limb.bone.name).find() ? .6 : 0);
            if (score < secondScore) {
                secondScore = score;
                second = limb;
            }
        }
        arm = best;
        other = isArm ? second : null;
        return true;
    }

    private static double score(Limb limb, Vector3f head) {
        double score = Math.min(4, reach(limb, head));
        if (RIGHT.matcher(limb.bone.name).find()) score -= .6;
        else if (LEFT.matcher(limb.bone.name).find()) score += .3;
        return score;
    }

    private static Vector3f root(Limb limb) { return limb.bone.space().transformPosition(new Vector3f(limb.bone.pivot)); }

    /** How many of its own lengths the limb is away from the head. */
    private static float reach(Limb limb, Vector3f head) {
        Matrix4f space = limb.bone.space();
        Vector3f joint = space.transformPosition(new Vector3f(limb.bone.pivot));
        return joint.distance(head) / Math.max(1e-3F, space.transformPosition(new Vector3f(limb.tip)).distance(joint));
    }

    private static Limb limb(Bone bone, boolean isArm) {
        List<float[]> boxes = new ArrayList<>();
        collect(bone, new Matrix4f(), boxes);
        if (boxes.isEmpty()) return null;
        float[] b = union(boxes);
        // The limb runs along the axis on which it gets farthest from its joint.
        float[] pivot = {bone.pivot.x, bone.pivot.y, bone.pivot.z};
        int axis = 0;
        float reach = 0;
        for (int i = 0; i < 3; i++) for (int end = 0; end < 2; end++) {
            float d = b[i + end * 3] - pivot[i];
            if (Math.abs(d) <= Math.abs(reach)) continue;
            reach = d;
            axis = i;
        }
        if (Math.abs(reach) < 0.04F) return null;
        float[] tip = {(b[0] + b[3]) / 2, (b[1] + b[4]) / 2, (b[2] + b[5]) / 2};
        tip[axis] = pivot[axis] + reach;
        Limb limb = new Limb(bone, new Vector3f(tip[0], tip[1], tip[2]), isArm);
        for (int i = 0; i < 3; i++) limb.aloof |= i != axis && Math.max(b[i] - pivot[i], pivot[i] - b[i + 3]) > .3F * Math.abs(reach);
        return limb;
    }

    // ---- the body ---------------------------------------------------------------------------------------------

    /** The two legs it stands on, or nothing. */
    final List<Limb> legs = new ArrayList<>();
    /** The parts that are carried by the legs, none inside another. */
    final List<Bone> trunk = new ArrayList<>();
    /** How high the hips are above the ground, and half the thickness of a leg. */
    float hips, thick;
    /** The part with a shape of its own that the legs hang on, or null: it goes down as a whole. */
    Bone pelvis;
    /** What bends above the pelvis: it carries the head and more; null if the trunk is one piece. */
    Bone waist;

    private void findBody(List<Bone> all) {
        List<Limb> found = new ArrayList<>();
        for (Bone bone : all) {
            if (!LEG.matcher(bone.name).find() || NOT_BODY.matcher(bone.name).find() || isIn(head, bone) || isIn(bone, head) || !bone.shown()) continue;
            if (found.stream().anyMatch(l -> isIn(bone, l.bone))) continue;
            Limb limb = limb(bone, false);
            if (limb == null) continue;
            Vector3f foot = limb.bone.space().transformPosition(new Vector3f(limb.tip)), hip = root(limb);
            float high = (hip.y - ground) * up;
            if (high < .1F || Math.abs(foot.y - ground) > high * .35F) continue;
            found.add(limb);
        }
        if (found.size() != 2 || (root(found.get(0)).x - root(found.get(1)).x) == 0) return;
        for (Bone root : roots) carried(root, found);
        legs.addAll(found);
        hips = (root(found.get(0)).y + root(found.get(1)).y) / 2;
        hips = (hips - ground) * up;
        List<float[]> boxes = new ArrayList<>();
        collect(found.get(0).bone, new Matrix4f(), boxes);
        float[] b = union(boxes);
        thick = Math.min(hips * .4F, (b[5] - b[2]) / 2);
    }

    private void carried(Bone bone, List<Limb> legs) {
        if (legs.stream().anyMatch(l -> l.bone == bone)) return;
        if (legs.stream().noneMatch(l -> isIn(l.bone, bone))) {
            trunk.add(bone);
            return;
        }
        if (!bone.boxes.isEmpty()) {
            if (pelvis != null) {
                trunk.add(bone);
                return;
            }
            pelvis = bone;
            // Down to the last part that holds both the legs and the head; what goes up from there is the waist.
            Bone at = bone;
            while (at != null) {
                Bone up = null;
                for (Bone child : at.children) if (isIn(head, child)) up = child;
                if (up == null || up == head) return;
                at = up;
                Bone candidate = up;
                if (legs.stream().noneMatch(l -> isIn(l.bone, candidate))) {
                    if (!candidate.boxes.isEmpty() || candidate.children.size() > 1) waist = candidate;
                    return;
                }
            }
            return;
        }
        for (Bone child : bone.children) carried(child, legs);
    }

    // ---- boxes ------------------------------------------------------------------------------------------------

    static boolean isIn(Bone bone, Bone ancestor) {
        for (Bone b = bone.parent; b != null; b = b.parent) if (b == ancestor) return true;
        return false;
    }

    /** Boxes of the bone and all below it. @param at identity to get them in the bone's own space, null for its boxes as they are */
    private static void collect(Bone bone, Matrix4f at, List<float[]> into) {
        Matrix4f m = at == null ? new Matrix4f() : at;
        for (float[] b : bone.boxes) into.add(transformed(b, m));
        for (Bone child : bone.children) {
            if (!child.visible() || NOT_BODY.matcher(child.name).find()) continue;
            Matrix4f next = new Matrix4f(m);
            child.apply(next);
            collect(child, next, into);
        }
    }

    private static float[] transformed(float[] b, Matrix4f m) {
        Vector3f min = new Vector3f(), max = new Vector3f();
        m.transformAab(b[0], b[1], b[2], b[3], b[4], b[5], min, max);
        return new float[] {min.x, min.y, min.z, max.x, max.y, max.z};
    }

    private static float[] union(List<float[]> boxes) {
        float[] u = boxes.get(0).clone();
        for (float[] b : boxes) for (int i = 0; i < 3; i++) {
            u[i] = Math.min(u[i], b[i]);
            u[i + 3] = Math.max(u[i + 3], b[i + 3]);
        }
        return u;
    }

    private static double volume(float[] b) { return (double) (b[3] - b[0]) * (b[4] - b[1]) * (b[5] - b[2]); }
}
