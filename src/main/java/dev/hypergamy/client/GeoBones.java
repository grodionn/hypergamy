package dev.hypergamy.client;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Bones of GeckoLib 4 and its fork AzureLib. Both keep their names in play, so neither has to be there when this mod is built. */
public final class GeoBones extends Bone {
    private static final Map<Class<?>, Map<String, Method>> METHODS = new HashMap<>();
    private final Object bone;
    private float baseX = 1, baseY = 1, baseZ = 1;

    /** @param bakedModel a BakedGeoModel */
    public static Rig rig(Object bakedModel) {
        List<Bone> roots = new ArrayList<>();
        for (Object bone : (List<?>) call(bakedModel, "topLevelBones")) roots.add(new GeoBones(bone));
        return new Rig(roots, 1, 0);
    }

    private GeoBones(Object bone) {
        super((String) call(bone, "getName"));
        this.bone = bone;
        pivot.set(get("getPivotX") / 16, get("getPivotY") / 16, get("getPivotZ") / 16);
        for (Object cube : (List<?>) call(bone, "getCubes")) {
            float[] b = null;
            for (Object quad : (Object[]) call(cube, "quads")) {
                if (quad == null) continue;
                for (Object vertex : (Object[]) call(quad, "vertices")) {
                    Vector3fc p = (Vector3fc) call(vertex, "position");
                    if (b == null) b = new float[] {p.x(), p.y(), p.z(), p.x(), p.y(), p.z()};
                    for (int i = 0; i < 3; i++) {
                        b[i] = Math.min(b[i], p.get(i));
                        b[i + 3] = Math.max(b[i + 3], p.get(i));
                    }
                }
            }
            if (b != null) boxes.add(b);
        }
        for (Object child : (List<?>) call(bone, "getChildBones")) adopt(new GeoBones(child));
    }

    private static Object call(Object on, String name, Object... arguments) {
        try {
            Method method = METHODS.computeIfAbsent(on.getClass(), c -> new HashMap<>()).get(name);
            if (method == null) {
                for (Method m : on.getClass().getMethods())
                    if (m.getName().equals(name) && m.getParameterCount() == arguments.length && !m.isBridge()) method = m;
                if (method == null) throw new IllegalStateException(on.getClass().getName() + " has no " + name);
                method.setAccessible(true);
                METHODS.get(on.getClass()).put(name, method);
            }
            return method.invoke(on, arguments);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private float get(String name) { return ((Number) call(bone, name)).floatValue(); }

    private void scale(float x, float y, float z) {
        call(bone, "setScaleX", x);
        call(bone, "setScaleY", y);
        call(bone, "setScaleZ", z);
    }

    private void angles(float x, float y, float z) {
        call(bone, "setRotX", x);
        call(bone, "setRotY", y);
        call(bone, "setRotZ", z);
    }

    @Override
    public void apply(Matrix4f m) {
        m.translate(-get("getPosX") / 16, get("getPosY") / 16, get("getPosZ") / 16).translate(pivot).rotate(rotation())
                .scale(get("getScaleX"), get("getScaleY"), get("getScaleZ")).translate(-pivot.x, -pivot.y, -pivot.z);
    }

    @Override
    public Quaternionf rotation() { return new Quaternionf().rotationZYX(get("getRotZ"), get("getRotY"), get("getRotX")); }

    @Override
    public void rotate(Quaternionf rotation) {
        Vector3f a = angles(rotation);
        angles(a.x, a.y, a.z);
    }

    @Override
    public void stretch(float x, float y, float z) { scale(baseX * x, baseY * y, baseZ * z); }

    @Override
    public void move(float x, float y, float z) { place(get("getPosX") - x * 16, get("getPosY") + y * 16, get("getPosZ") + z * 16); }

    private void place(float x, float y, float z) {
        call(bone, "setPosX", x);
        call(bone, "setPosY", y);
        call(bone, "setPosZ", z);
    }

    @Override
    public boolean visible() { return !(Boolean) call(bone, "isHidden"); }

    @Override
    public void show(boolean visible) { call(bone, "setHidden", !visible); }

    @Override
    public Runnable save() {
        float px = get("getPosX"), py = get("getPosY"), pz = get("getPosZ"), rx = get("getRotX"), ry = get("getRotY"), rz = get("getRotZ"), sx = baseX = get("getScaleX"), sy = baseY = get("getScaleY"), sz = baseZ = get("getScaleZ");
        boolean seen = visible();
        return () -> {
            place(px, py, pz);
            angles(rx, ry, rz);
            scale(sx, sy, sz);
            if (seen != visible()) show(seen);
        };
    }
}
