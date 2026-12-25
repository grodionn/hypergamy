package dev.hypergamy.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Boxes waiting to be drawn. Texture cells are the 16 squares of textures/entity/scene.png. */
public final class Mesh {
    public static final int STEEL = 0, POLYMER = 1, WOOD = 2, BRASS = 3, GLOVE = 4, FLASH = 6, SMOKE = 7, RED = 8, INK = 9, EDGE = 10, SHINE = 11, WATER = 5, FOAM = 12;

    public interface Sink { void vertex(float x, float y, float z, float u, float v, int argb, float nx, float ny, float nz, boolean bright); }

    private static final int STRIDE = 10;
    private float[] data = new float[4096];
    private int size;

    public boolean isEmpty() { return size == 0; }

    public void draw(Sink sink) {
        for (int i = 0; i < size; i += STRIDE)
            sink.vertex(data[i], data[i + 1], data[i + 2], data[i + 3], data[i + 4], Float.floatToRawIntBits(data[i + 5]), data[i + 6], data[i + 7], data[i + 8], data[i + 9] != 0);
    }

    public void box(Matrix4f at, float x0, float y0, float z0, float x1, float y1, float z1, int cell) { box(at, x0, y0, z0, x1, y1, z1, cell, 0xFFFFFFFF, false); }

    public void box(Matrix4f at, float x0, float y0, float z0, float x1, float y1, float z1, int cell, int argb, boolean bright) {
        face(at, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, cell, argb, bright);
        face(at, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, cell, argb, bright);
        face(at, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, cell, argb, bright);
        face(at, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, cell, argb, bright);
        face(at, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, cell, argb, bright);
        face(at, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, cell, argb, bright);
    }

    private void face(Matrix4f at, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                      float dx, float dy, float dz, float nx, float ny, float nz, int cell, int argb, boolean bright) {
        // A sixteenth of a pixel inside the cell, so that its neighbours never bleed in.
        float u0 = (cell % 4) / 4F + .001F, v0 = (cell / 4) / 4F + .001F, u1 = u0 + .248F, v1 = v0 + .248F;
        Vector3f n = at.transformDirection(new Vector3f(nx, ny, nz));
        if (n.lengthSquared() > 1e-12F) n.normalize();
        put(at, ax, ay, az, u0, v1, argb, n, bright);
        put(at, bx, by, bz, u1, v1, argb, n, bright);
        put(at, cx, cy, cz, u1, v0, argb, n, bright);
        put(at, dx, dy, dz, u0, v0, argb, n, bright);
    }

    private void put(Matrix4f at, float x, float y, float z, float u, float v, int argb, Vector3f n, boolean bright) {
        if (size + STRIDE > data.length) data = java.util.Arrays.copyOf(data, data.length * 2);
        Vector3f p = at.transformPosition(new Vector3f(x, y, z));
        float[] row = {p.x, p.y, p.z, u, v, Float.intBitsToFloat(argb), n.x, n.y, n.z, bright ? 1 : 0};
        System.arraycopy(row, 0, data, size, STRIDE);
        size += STRIDE;
    }

    /** A bar of the given thickness from one point to another. */
    public void bar(Vector3f from, Vector3f to, float thick, int cell, int argb, boolean bright) {
        Vector3f d = new Vector3f(to).sub(from);
        float length = d.length();
        if (length < 1e-5F) return;
        Matrix4f at = new Matrix4f().translation(from).rotate(new org.joml.Quaternionf().rotationTo(new Vector3f(0, 1, 0), d.div(length)));
        box(at, -thick / 2, 0, -thick / 2, thick / 2, length, thick / 2, cell, argb, bright);
    }

    /**
     * A convex shape cut out of a plate, with its edges ground off.
     * @param xy its corners, against the clock @param z0 and z1 the two sides @param bevel how much of the edge is ground off
     */
    public void plate(Matrix4f at, float[] xy, float z0, float z1, float bevel, int cell) {
        int n = xy.length / 2;
        float x0 = 1e9F, y0 = 1e9F, x1 = -1e9F, y1 = -1e9F, cx = 0, cy = 0;
        for (int i = 0; i < n; i++) {
            float x = xy[i * 2], y = xy[i * 2 + 1];
            x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y);
            cx += x / n; cy += y / n;
        }
        // The face is the shape moved in by the bevel from every edge.
        float[] in = new float[n * 2];
        for (int i = 0; i < n; i++) {
            int p = (i + n - 1) % n, q = (i + 1) % n;
            float ax = xy[i * 2] - xy[p * 2], ay = xy[i * 2 + 1] - xy[p * 2 + 1], bx = xy[q * 2] - xy[i * 2], by = xy[q * 2 + 1] - xy[i * 2 + 1];
            float al = (float) Math.hypot(ax, ay), bl = (float) Math.hypot(bx, by), nx = -ay / al - by / bl, ny = ax / al + bx / bl;
            float k = bevel * 2 / Math.max(.3F, nx * nx + ny * ny);
            in[i * 2] = xy[i * 2] + nx * k;
            in[i * 2 + 1] = xy[i * 2 + 1] + ny * k;
        }
        float w = Math.max(.01F, x1 - x0), h = Math.max(.01F, y1 - y0), u0 = (cell % 4) / 4F + .004F, v0 = (cell / 4) / 4F + .004F, size = .242F;
        for (int end = 0; end < 2; end++) {
            float z = end == 0 ? z0 : z1, side = end == 0 ? -1 : 1, edge = z - side * bevel;
            Vector3f flat = normal(at, 0, 0, side);
            for (int i = 0; i < n; i++) {
                int q = (i + 1) % n, a = end == 0 ? q : i, b = end == 0 ? i : q;
                float[] c = {cx, cy, in[a * 2], in[a * 2 + 1], in[b * 2], in[b * 2 + 1], (in[b * 2] + cx) / 2, (in[b * 2 + 1] + cy) / 2};
                for (int k = 0; k < 4; k++) put(at, c[k * 2], c[k * 2 + 1], z, u0 + size * (c[k * 2] - x0) / w, v0 + size * (y1 - c[k * 2 + 1]) / h, 0xFFFFFFFF, flat, false);
                float ex = xy[b * 2] - xy[a * 2], ey = xy[b * 2 + 1] - xy[a * 2 + 1];
                Vector3f slope = normal(at, side * ey, -side * ex, side * (float) Math.hypot(ex, ey));
                if (bevel > 0) quad(at, new float[] {in[a * 2], in[a * 2 + 1], z, xy[a * 2], xy[a * 2 + 1], edge, xy[b * 2], xy[b * 2 + 1], edge, in[b * 2], in[b * 2 + 1], z}, u0, v0, size, 0xFFFFFFFF, slope, false);
            }
        }
        for (int i = 0; i < n; i++) {
            int q = (i + 1) % n;
            Vector3f out = normal(at, xy[q * 2 + 1] - xy[i * 2 + 1], xy[i * 2] - xy[q * 2], 0);
            quad(at, new float[] {xy[i * 2], xy[i * 2 + 1], z1 - bevel, xy[i * 2], xy[i * 2 + 1], z0 + bevel, xy[q * 2], xy[q * 2 + 1], z0 + bevel, xy[q * 2], xy[q * 2 + 1], z1 - bevel}, u0, v0, size, 0xFFFFFFFF, out, false);
        }
    }

    private static Vector3f normal(Matrix4f at, float x, float y, float z) {
        Vector3f n = at.transformDirection(new Vector3f(x, y, z));
        return n.lengthSquared() > 1e-12F ? n.normalize() : new Vector3f(0, 1, 0);
    }

    private void quad(Matrix4f at, float[] p, float u, float v, float size, int argb, Vector3f n, boolean bright) {
        put(at, p[0], p[1], p[2], u, v + size, argb, n, bright);
        put(at, p[3], p[4], p[5], u + size, v + size, argb, n, bright);
        put(at, p[6], p[7], p[8], u + size, v, argb, n, bright);
        put(at, p[9], p[10], p[11], u, v, argb, n, bright);
    }

    /** A disc or a pin: a plate with eight corners round the z axis. */
    public void pin(Matrix4f at, float x, float y, float r, float z0, float z1, float bevel, int cell) {
        float[] xy = new float[16];
        for (int i = 0; i < 8; i++) {
            xy[i * 2] = x + r * (float) Math.cos((i + .5) * Math.PI / 4);
            xy[i * 2 + 1] = y + r * (float) Math.sin((i + .5) * Math.PI / 4);
        }
        plate(at, xy, z0, z1, bevel, cell);
    }

    /**
     * Something liquid: a ball of radius 1 round the y axis, smooth, that can be drawn out into a drop.
     * @param point 0 for a ball, 1 for a sharp upper end @param tail how much longer the upper half is
     */
    public void liquid(Matrix4f at, int sides, int rings, float point, float tail, int low, int high, boolean bright) {
        float u = (FOAM % 4) / 4F + .125F, v = (FOAM / 4) / 4F + .125F;
        for (int i = 0; i < rings; i++) for (int j = 0; j < sides; j++) for (int k = 0; k < 4; k++) {
            float t = (i + (k == 1 || k == 2 ? 1 : 0)) / (float) rings, a = (j + (k >= 2 ? 1 : 0)) * 2 * (float) Math.PI / sides;
            float y = -(float) Math.cos(t * Math.PI), r = (float) Math.sin(t * Math.PI), nx = r;
            if (y > 0) r *= 1 - point * .55F * y;
            float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
            put(at, r * cos, y > 0 ? y * (1 + tail) : y, r * sin, u, v, mixed(low, high, t), normal(at, nx * cos, y / (1 + (y > 0 ? tail : 0)), nx * sin), bright);
        }
    }

    private static int mixed(int a, int b, float t) {
        int c = 0;
        for (int s = 0; s < 32; s += 8) c |= Math.round((a >>> s & 255) * (1 - t) + (b >>> s & 255) * t) << s;
        return c;
    }
}
