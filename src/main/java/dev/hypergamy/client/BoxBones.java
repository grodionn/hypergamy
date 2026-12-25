package dev.hypergamy.client;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Bones of the libraries that kept the model boxes of old game versions: Citadel (Alex's Mobs, Ice and Fire) and its
 * relatives. They are told by their fields, rotationPointX and so on.
 */
public final class BoxBones extends Bone {
    private static final Map<Class<?>, Map<String, Field>> FIELDS = new HashMap<>();
    private final Object box;
    private float baseX = 1, baseY = 1, baseZ = 1;

    /** @return the rig of a model that keeps such boxes in its fields, or null */
    public static Rig rig(Object model) {
        Map<Object, String> named = new IdentityHashMap<>();
        List<Object> order = new ArrayList<>();
        for (Class<?> c = model.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
                Object value;
                try {
                    f.setAccessible(true);
                    value = f.get(model);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    continue;
                }
                Object[] several = value instanceof Object[] a ? a : new Object[] {value};
                for (int i = 0; i < several.length; i++) {
                    if (several[i] == null || field(several[i].getClass(), "rotationPointX") == null || field(several[i].getClass(), "rotateAngleX") == null) continue;
                    if (named.putIfAbsent(several[i], several.length > 1 ? f.getName() + i : f.getName()) == null) order.add(several[i]);
                }
            }
        }
        if (order.isEmpty()) return null;
        Set<Object> below = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Object box : order) if (children(box) != null) below.addAll(children(box));
        List<Bone> roots = new ArrayList<>();
        for (Object box : order) if (!below.contains(box)) roots.add(new BoxBones(box, named));
        return new Rig(roots, -1, 1.5F);
    }

    private BoxBones(Object box, Map<Object, String> named) {
        super(named.getOrDefault(box, "part"));
        this.box = box;
        Object cubes = read(box, "cubeList");
        if (cubes instanceof Collection<?> list) for (Object cube : list) {
            float[] b = new float[6];
            String[] names = {"posX1", "posY1", "posZ1", "posX2", "posY2", "posZ2"};
            boolean known = true;
            for (int i = 0; i < 6; i++) {
                Object v = read(cube, names[i]);
                known &= v != null;
                if (v != null) b[i] = ((Number) v).floatValue() / 16;
            }
            if (known) boxes.add(new float[] {Math.min(b[0], b[3]), Math.min(b[1], b[4]), Math.min(b[2], b[5]), Math.max(b[0], b[3]), Math.max(b[1], b[4]), Math.max(b[2], b[5])});
        }
        Collection<?> children = children(box);
        if (children != null) for (Object child : children) if (field(child.getClass(), "rotationPointX") != null) adopt(new BoxBones(child, named));
    }

    private static Collection<?> children(Object box) { return read(box, "childModels") instanceof Collection<?> c ? c : null; }

    private static Field field(Class<?> type, String name) {
        Map<String, Field> known = FIELDS.computeIfAbsent(type, c -> new HashMap<>());
        if (known.containsKey(name)) return known.get(name);
        Field found = null;
        for (Class<?> c = type; c != null && c != Object.class && found == null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                found = f;
            } catch (ReflectiveOperationException | RuntimeException e) {
                // Look further up.
            }
        }
        known.put(name, found);
        return found;
    }

    private static Object read(Object on, String name) {
        Field f = field(on.getClass(), name);
        try {
            return f == null ? null : f.get(on);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    private float get(String name, float otherwise) { return read(box, name) instanceof Number n ? n.floatValue() : otherwise; }

    private void set(String name, Object value) {
        Field f = field(box.getClass(), name);
        try {
            if (f != null) f.set(box, value);
        } catch (IllegalAccessException e) {
            // Final in this fork: the part stays as it is.
        }
    }

    private void set(float rx, float ry, float rz) {
        set("rotateAngleX", rx);
        set("rotateAngleY", ry);
        set("rotateAngleZ", rz);
    }

    private void scale(float x, float y, float z) {
        set("scaleX", x);
        set("scaleY", y);
        set("scaleZ", z);
    }

    @Override
    public void apply(Matrix4f m) {
        m.translate(get("rotationPointX", 0) / 16, get("rotationPointY", 0) / 16, get("rotationPointZ", 0) / 16).rotate(rotation())
                .scale(get("scaleX", 1), get("scaleY", 1), get("scaleZ", 1));
    }

    @Override
    public Quaternionf rotation() { return new Quaternionf().rotationZYX(get("rotateAngleZ", 0), get("rotateAngleY", 0), get("rotateAngleX", 0)); }

    @Override
    public void rotate(Quaternionf rotation) {
        Vector3f a = angles(rotation);
        set(a.x, a.y, a.z);
    }

    @Override
    public void stretch(float x, float y, float z) { scale(baseX * x, baseY * y, baseZ * z); }

    @Override
    public void move(float x, float y, float z) { place(get("rotationPointX", 0) + x * 16, get("rotationPointY", 0) + y * 16, get("rotationPointZ", 0) + z * 16); }

    private void place(float x, float y, float z) {
        set("rotationPointX", x);
        set("rotationPointY", y);
        set("rotationPointZ", z);
    }

    @Override
    public boolean visible() { return !(read(box, "showModel") instanceof Boolean shown) || shown; }

    @Override
    public void show(boolean visible) { set("showModel", visible); }

    @Override
    public Runnable save() {
        float px = get("rotationPointX", 0), py = get("rotationPointY", 0), pz = get("rotationPointZ", 0), rx = get("rotateAngleX", 0), ry = get("rotateAngleY", 0), rz = get("rotateAngleZ", 0), sx = baseX = get("scaleX", 1), sy = baseY = get("scaleY", 1), sz = baseZ = get("scaleZ", 1);
        boolean seen = visible();
        return () -> {
            place(px, py, pz);
            set(rx, ry, rz);
            scale(sx, sy, sz);
            show(seen);
        };
    }
}
