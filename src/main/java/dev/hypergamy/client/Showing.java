package dev.hypergamy.client;

import org.joml.Matrix4f;

/** The player's own hand: the leaflet swings round to face whoever is in front, and back when the button is let go. */
public final class Showing {
    private static final long HOLD = 450_000_000L;
    private static final float TURN = 220_000_000F;
    private static long clicked = Long.MIN_VALUE / 2, seen;
    private static float turned;

    private Showing() {}

    public static void clicked() { clicked = System.nanoTime(); }

    /** @param side 1 for the right hand, -1 for the left. @return what to put before the hand's own transform, or null */
    public static Matrix4f swing(int side) {
        long now = System.nanoTime();
        float step = Math.min(1, (now - seen) / TURN);
        seen = now;
        turned = Math.max(0, Math.min(1, turned + (now - clicked < HOLD ? step : -step)));
        if (turned == 0) return null;
        float k = turned * turned * (3 - 2 * turned);
        // About the middle of the leaflet as it is held.
        float x = side * .62F, y = -.3F, z = -.72F;
        return new Matrix4f().translate(x - side * .3F * k, y + .12F * k, z - .3F * k)
                .rotateY(side * (float) Math.PI * k).rotateX(.12F * k).translate(-x, -y, -z);
    }
}
