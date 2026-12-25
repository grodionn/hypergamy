package dev.hypergamy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.hypergamy.Compat;
import dev.hypergamy.Hypergamy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** Where the scene meets the renderers of 26.x, which first collect what is to be drawn and pose the models later. */
public final class Stage {
    private static final int FULL_BRIGHT = 0xF000F0;

    /** Render states carry the age of the scene from the entity to the renderer. */
    public interface Sad {
        float hypergamy$age();
        void hypergamy$age(float age);
    }

    private Stage() {}

    public static float age(Object state) { 
        if (!(state instanceof Sad sad) || sad.hypergamy$age() < 0) return -1;
        if (state instanceof EntityRenderState seen) Sorrow.eyesAt(seen.eyeHeight, seen.boundingBoxHeight);
        return sad.hypergamy$age();
    }

    /** The model is about to be collected: finds out where its hands and eyes will be and collects the props. */
    public static <S extends LivingEntityRenderState> void collect(S state, EntityModel<? super S> model, PoseStack pose, SubmitNodeCollector collector) {
        float age = age(state);
        if (age < 0) return;
        model.setupAnim(state);
        Mesh mesh = new Mesh();
        if (Sorrow.act(rig(model), age, mesh)) submit(mesh, pose, collector, state.lightCoords);
        Sorrow.restore();
    }

    /** Any model of the monster, its clothes too, has just been posed by the game. */
    public static void pose(Object state, Model<?> model) {
        float age = age(state);
        if (age >= 0 && model instanceof EntityModel<?>) Sorrow.act(rig(model), age, null);
    }

    private static Rig rig(Model<?> model) { return Sorrow.rig(model, () -> PartBones.rig(model, model.root())); }

    /** The monster is collected. If its renderer never came by, the scene is played around its hitbox. */
    public static void finish(EntityRenderState state, double x, double y, double z, PoseStack pose, SubmitNodeCollector collector) {
        float age = age(state);
        if (age < 0 || Sorrow.acted()) return;
        pose.pushPose();
        pose.translate(x, y, z);
        turn(pose, new Quaternionf().rotationY((float) Math.toRadians(180 - (state instanceof LivingEntityRenderState mob ? mob.bodyRot : 0))));
        Mesh mesh = new Mesh();
        Actor.act(state.boundingBoxWidth, state.boundingBoxHeight, state.eyeHeight, age, mesh);
        submit(mesh, pose, collector, state.lightCoords);
        pose.popPose();
    }

    private static void turn(PoseStack pose, Quaternionf by) {
        pose.last().pose().rotate(by);
        pose.last().normal().rotate(by);
    }

    private static void submit(Mesh mesh, PoseStack pose, SubmitNodeCollector collector, int light) {
        collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(Compat.id("textures/entity/scene.png")), (at, out) -> draw(mesh, at, out, light));
    }

    private static void draw(Mesh mesh, PoseStack.Pose pose, VertexConsumer out, int light) {
        mesh.draw((x, y, z, u, v, argb, nx, ny, nz, bright) -> out.addVertex(pose, x, y, z).setColor(argb).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(bright ? FULL_BRIGHT : light).setNormal(pose, nx, ny, nz));
    }

    /** The game dips an item that has been used and raises it again; a leaflet is only turned round. */
    public static boolean onlyShown(InteractionHand hand) {
        var player = Minecraft.getInstance().player;
        return player != null && player.getItemInHand(hand).getItem() == Hypergamy.leaflet;
    }

    public static void turnLeaflet(InteractionHand hand, ItemStack stack, PoseStack pose) {
        var player = Minecraft.getInstance().player;
        if (player == null || stack.getItem() != Hypergamy.leaflet) return;
        boolean right = (hand == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT);
        Matrix4f swing = Showing.swing(right ? 1 : -1);
        if (swing == null) return;
        pose.last().pose().mul(swing);
        pose.last().normal().mul(new Matrix3f(swing));
    }
}
