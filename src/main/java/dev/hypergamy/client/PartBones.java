package dev.hypergamy.client;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Bones of the game's own models. */
public final class PartBones extends Bone {
    /** Every part learns its name when its parent is made; the fields of the game's models are nameless in play. */
    public interface Named {
        String hypergamy$name();
        ModelPart hypergamy$parent();
        void hypergamy$name(String name, ModelPart parent);
        List<ModelPart.Cube> hypergamy$cubes();
        java.util.Map<String, ModelPart> hypergamy$children();
    }

    private final ModelPart part;
    private float baseX = 1, baseY = 1, baseZ = 1;

    /** @param root the one part everything hangs on, or null to look through the fields of the model */
    public static Rig rig(Object model, ModelPart root) {
        List<Bone> roots = new ArrayList<>();
        if (root != null) roots.add(new PartBones(root));
        else for (ModelPart part : inFields(model)) roots.add(new PartBones(part));
        if (roots.isEmpty()) return BoxBones.rig(model);
        Rig rig = new Rig(roots, -1, 1.501F);
        return rig.usable() ? rig : BoxBones.rig(model);
    }

    private static List<ModelPart> inFields(Object model) {
        Set<ModelPart> found = Collections.newSetFromMap(new IdentityHashMap<>());
        List<ModelPart> order = new ArrayList<>();
        for (Class<?> c = model.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
                try {
                    f.setAccessible(true);
                    Object value = f.get(model);
                    Collection<?> several = value instanceof ModelPart[] a ? List.of(a) : value instanceof Collection<?> l ? l : value == null ? List.of() : List.of(value);
                    for (Object one : several) if (one instanceof ModelPart part && found.add(part)) order.add(part);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    // Some other library's field.
                }
            }
        }
        order.removeIf(part -> {
            for (ModelPart p = named(part).hypergamy$parent(); p != null; p = named(p).hypergamy$parent()) if (found.contains(p)) return true;
            return false;
        });
        return order;
    }

    private static Named named(ModelPart part) { return (Named) (Object) part; }

    private PartBones(ModelPart part) {
        super(named(part).hypergamy$name() == null ? "root" : named(part).hypergamy$name());
        this.part = part;
        for (ModelPart.Cube c : named(part).hypergamy$cubes()) boxes.add(new float[] {c.minX / 16, c.minY / 16, c.minZ / 16, c.maxX / 16, c.maxY / 16, c.maxZ / 16});
        for (ModelPart child : named(part).hypergamy$children().values()) adopt(new PartBones(child));
    }

    @Override
    public void apply(Matrix4f m) { m.translate(part.x / 16, part.y / 16, part.z / 16).rotate(rotation()).scale(part.xScale, part.yScale, part.zScale); }

    @Override
    public Quaternionf rotation() { return new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot); }

    @Override
    public void rotate(Quaternionf rotation) {
        Vector3f a = angles(rotation);
        part.xRot = a.x;
        part.yRot = a.y;
        part.zRot = a.z;
    }

    @Override
    public void stretch(float x, float y, float z) {
        part.xScale = baseX * x;
        part.yScale = baseY * y;
        part.zScale = baseZ * z;
    }

    @Override
    public void move(float x, float y, float z) {
        part.x += x * 16;
        part.y += y * 16;
        part.z += z * 16;
    }

    @Override
    public boolean visible() { return part.visible; }

    @Override
    public void show(boolean visible) { part.visible = visible; }

    @Override
    public Runnable save() {
        float px = part.x, py = part.y, pz = part.z, rx = part.xRot, ry = part.yRot, rz = part.zRot, sx = baseX = part.xScale, sy = baseY = part.yScale, sz = baseZ = part.zScale;
        boolean seen = part.visible;
        return () -> {
            part.x = px;
            part.y = py;
            part.z = pz;
            part.xRot = rx;
            part.yRot = ry;
            part.zRot = rz;
            part.xScale = sx;
            part.yScale = sy;
            part.zScale = sz;
            part.visible = seen;
        };
    }
}
