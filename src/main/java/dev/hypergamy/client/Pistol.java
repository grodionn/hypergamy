package dev.hypergamy.client;

import static dev.hypergamy.client.Mesh.*;

import org.joml.Matrix4f;

/**
 * The pistol, after the big nickel one of the films: a heavy barrel with a rib, a short slide behind it and walnut on the
 * grip. It exists only in the scene: there is no item. Units are pixels: the muzzle points along +x, the grip hangs down
 * along -y and the hand closes round the origin.
 */
final class Pistol {
    /** From the hand to the muzzle, and the height of the bore above the hand. */
    static final float REACH = 20.6F, BORE = 8.6F, LENGTH = 28;

    /** Seen from the muzzle: flat sides that lean in towards the rib. */
    private static final float[] BARREL = {-2.1F, 5.9F, 2.1F, 5.9F, 2.5F, 6.6F, 2.5F, 9, 1.2F, 11.3F, -1.2F, 11.3F, -2.5F, 9, -2.5F, 6.6F};
    private static final float[] GAS = {-1.3F, 4.3F, 1.3F, 4.3F, 1.9F, 5, 1.9F, 6, -1.9F, 6, -1.9F, 5};
    private static final float[] SLIDE = {-2.7F, 5.9F, 2.7F, 5.9F, 2.95F, 6.4F, 2.95F, 9.4F, 1.8F, 11.7F, -1.8F, 11.7F, -2.95F, 9.4F, -2.95F, 6.4F};
    private static final float[] FRAME = {-10.2F, 4.5F, -7.6F, 3.2F, -4, 2.6F, 11, 2.6F, 14.6F, 4.5F, 14.6F, 5.9F, -8.6F, 5.9F, -10, 5.3F};
    private static final float[] GRIP = {-4.9F, -12.2F, 3.9F, -12, 4, 0, -4.2F, 0, -4.3F, -2.6F, -5.2F, -7};
    private static final float[] WALNUT = {-4, -11.2F, 2.5F, -11, 2.9F, -1.4F, -3, -1.4F, -3.4F, -3, -4.2F, -7};
    private static final float[] FOOT = {-5.2F, -13.7F, 4.4F, -13.3F, 4.3F, -12, -5.1F, -12.2F};
    private static final float[] GUARD = {9.9F, 3, 11.3F, 1, 10.7F, -1, 9, -1.8F, 5, -1.7F, 2.7F, -.6F, 1.9F, 1};

    private Pistol() {}

    /** @param slide how far the slide is back, 0 to 1 @param hammer 1 when cocked @param trigger 1 when pulled */
    static void draw(Mesh mesh, Matrix4f at, float slide, float hammer, float trigger) {
        Matrix4f along = new Matrix4f(at).rotateY((float) Math.PI / 2);
        // Barrel, with the gas tube under it and the rib on top.
        mesh.plate(along, BARREL, -1, 20.4F, .45F, SHINE);
        mesh.plate(along, GAS, 3, 18.6F, .4F, STEEL);
        mesh.box(at, 4.6F, 11.2F, -.85F, 19.4F, 11.75F, .85F, STEEL);
        for (int i = 0; i < 8; i++) mesh.box(at, 5.4F + i * 1.35F, 11.3F, -.95F, 5.95F + i * 1.35F, 11.85F, .95F, INK);
        for (int z = -1; z <= 1; z += 2) mesh.box(at, 6, 7.1F, z * 2.5F - .08F, 18.6F, 7.35F, z * 2.5F + .08F, EDGE);
        mesh.pin(along, 0, BORE, 1.55F, 20.2F, 20.6F, .15F, STEEL);
        mesh.pin(along, 0, BORE, 1.05F, 20.3F, 20.65F, 0, INK);
        mesh.pin(along, 0, 5.1F, .6F, 18.4F, 18.75F, 0, INK);
        mesh.plate(at, new float[] {16.6F, 11.6F, 19, 11.6F, 18.7F, 13, 17.8F, 13}, -.4F, .4F, .1F, EDGE);
        mesh.box(at, 17.35F, 12.2F, -.25F, 17.6F, 12.75F, .25F, RED, 0xFFFFFFFF, true);

        // Frame with its tail over the hand, guard, trigger.
        mesh.plate(at, FRAME, -2.3F, 2.3F, .5F, SHINE);
        for (int i = 0; i + 3 < GUARD.length; i += 2) bar(mesh, at, GUARD[i], GUARD[i + 1], GUARD[i + 2], GUARD[i + 3], .55F, 1, STEEL);
        Matrix4f pull = new Matrix4f(at).translate(6.1F, 2.8F, 0).rotateZ(-.1F - .4F * trigger);
        bar(mesh, pull, 0, .3F, .15F, -1.6F, .5F, .55F, BRASS);
        bar(mesh, pull, .15F, -1.5F, .9F, -3.1F, .42F, .55F, BRASS);
        for (int z = -1; z <= 1; z += 2) {
            float side = z * 2.3F;
            pin(mesh, at, 7.2F, 3.8F, .5F, side, z, STEEL);
            pin(mesh, at, -5.6F, 4.4F, .55F, side, z, STEEL);
            mesh.box(at, .4F, 4.55F, side - .3F, 5.4F, 5.35F, side + .3F, EDGE);
            mesh.box(at, .2F, 4.4F, side - .5F, 1.5F, 5.5F, side + .5F, EDGE);
            pin(mesh, at, 2.4F, 1.9F, .75F, z * 1.9F, z, EDGE);
        }

        // The grip leans back; walnut on both sides, rubber where the fingers go.
        Matrix4f grip = new Matrix4f(at).translate(-2, 3.2F, 0).rotateZ(-.24F);
        mesh.plate(grip, GRIP, -2.1F, 2.1F, .7F, POLYMER);
        mesh.plate(grip, WALNUT, -2.8F, 2.8F, .6F, WOOD);
        for (int i = 0; i < 3; i++) mesh.pin(grip, 3.55F, -9.7F + i * 3, 1.05F, -1.7F, 1.7F, .5F, POLYMER);
        for (int z = -1; z <= 1; z += 2) {
            pin(mesh, grip, -.5F, -5.6F, .95F, z * 2.75F, z, BRASS);
            pin(mesh, grip, -.7F, -10, .4F, z * 2.75F, z, SHINE);
        }
        mesh.plate(grip, FOOT, -2.3F, 2.3F, .4F, STEEL);

        // The slide runs back over the hand and throws the case out.
        Matrix4f back = new Matrix4f(at).translate(-5.5F * slide, 0, 0), s = new Matrix4f(back).rotateY((float) Math.PI / 2);
        mesh.plate(s, SLIDE, -8.8F, 3.6F, .5F, SHINE);
        for (int z = -1; z <= 1; z += 2) {
            mesh.box(back, 3.2F, 5.95F, z * 2.6F - .3F, 9.4F, 7, z * 2.6F + .3F, SHINE);
            for (int i = 0; i < 7; i++) mesh.box(new Matrix4f(back).translate(-7.9F + i * .8F, 6.5F, z * 2.93F).rotateZ(-.18F), 0, 0, -.09F, .36F, 2.9F, .09F, EDGE);
            pin(mesh, back, -1.3F, 7.7F, .8F, z * 2.95F, z, EDGE);
            bar(mesh, new Matrix4f(back).translate(0, 0, z * 3.25F), -1.3F, 7.7F, .7F, 8.3F, .35F, .22F, EDGE);
            mesh.plate(back, new float[] {-8.2F, 11.6F, -6.4F, 11.6F, -6.8F, 12.9F, -8.2F, 12.9F}, z * 1.15F - .55F, z * 1.15F + .55F, .1F, EDGE);
            mesh.box(back, -8.3F, 12.1F, z * 1.15F - .22F, -8.15F, 12.55F, z * 1.15F + .22F, GLOVE, 0xFFFFFFFF, true);
        }
        mesh.box(back, .9F, 9.5F, -2.75F, 3.65F, 11.8F, .4F, INK);
        mesh.box(back, 1.2F, 9.7F, -2.55F, 3.5F, 11, -1, BRASS);
        Matrix4f h = new Matrix4f(at).translate(-8.7F, 5.6F, 0).rotateZ(.95F * hammer);
        bar(mesh, h, 0, 0, -.5F, 3, .6F, .65F, STEEL);
        mesh.pin(h, -.9F, 3.4F, 1, -.7F, .7F, .2F, STEEL);
        mesh.pin(h, -.9F, 3.4F, .45F, -.75F, .75F, 0, INK);
    }

    private static void pin(Mesh mesh, Matrix4f at, float x, float y, float r, float side, int z, int cell) {
        mesh.pin(at, x, y, r, z < 0 ? side - .25F : side - .3F, z < 0 ? side + .3F : side + .25F, .08F, cell);
    }

    /** A strip from one point of the side view to another. */
    private static void bar(Mesh mesh, Matrix4f at, float x0, float y0, float x1, float y1, float half, float deep, int cell) {
        float l = (float) Math.hypot(x1 - x0, y1 - y0), x = (x1 - x0) / l * half, y = (y1 - y0) / l * half;
        x0 -= x * .5F; y0 -= y * .5F; x1 += x * .5F; y1 += y * .5F;
        mesh.plate(at, new float[] {x0 + y, y0 - x, x1 + y, y1 - x, x1 - y, y1 + x, x0 - y, y0 + x}, -deep, deep, Math.min(half, deep) * .35F, cell);
    }
}
