package dev.hypergamy.client;

import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** One moving part of a model, whichever library drew it. Lengths are in blocks. */
public abstract class Bone {
    public final String name;
    public Bone parent;
    public final List<Bone> children = new ArrayList<>();
    /** Cubes as min and max corners, in the space the part's own transform leads to. */
    public final List<float[]> boxes = new ArrayList<>();
    /** The joint, in the same space as the boxes. */
    public final Vector3f pivot = new Vector3f();

    protected Bone(String name) { this.name = name.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(java.util.Locale.ROOT); }

    protected final void adopt(Bone child) { child.parent = this; children.add(child); }

    /** Multiplies the matrix with this part's present transform. */
    public abstract void apply(Matrix4f matrix);
    public abstract Quaternionf rotation();
    public abstract void rotate(Quaternionf rotation);
    /** Makes the part this many times as long as it is now, along x, y and z. */
    public abstract void stretch(float x, float y, float z);
    /** Moves the joint, in the space of the parent. */
    public abstract void move(float x, float y, float z);
    public abstract boolean visible();
    public abstract void show(boolean visible);
    /** Remembers the present pose. @return what puts it back */
    public abstract Runnable save();

    /** Rotations are kept as angles about z, then y, then x by every library this mod knows. */
    protected static Vector3f angles(Quaternionf q) {
        Matrix4f m = new Matrix4f().rotation(q);
        float sin = Math.max(-1, Math.min(1, -m.m02()));
        if (Math.abs(sin) > 0.99999F) return new Vector3f((float) Math.atan2(-m.m21(), m.m11()), (float) Math.asin(sin), 0);
        return new Vector3f((float) Math.atan2(m.m12(), m.m22()), (float) Math.asin(sin), (float) Math.atan2(m.m01(), m.m00()));
    }

    /** The space of this part, counted from the root of the model. */
    public Matrix4f space() {
        Matrix4f m = parent == null ? new Matrix4f() : parent.space();
        apply(m);
        return m;
    }

    public boolean shown() { return visible() && (parent == null || parent.shown()); }

    public void all(List<Bone> into) {
        into.add(this);
        for (Bone child : children) child.all(into);
    }
}
