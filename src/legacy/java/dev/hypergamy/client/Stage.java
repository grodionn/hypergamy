package dev.hypergamy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.hypergamy.Compat;
import dev.hypergamy.Hypergamy;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/** Where the scene meets the renderers of 1.20.1 and 1.21.1. */
public final class Stage {
    private record Prop(Mesh mesh, PoseStack.Pose pose, int light) {}

    /** Drawn when the monster is finished: asking for another buffer half way would close the one its model is written to. */
    private static final List<Prop> PROPS = new ArrayList<>();

    private Stage() {}

    /** The model has just been posed by the game; it is about to be drawn. */
    public static void act(Entity entity, float partialTick, EntityModel<?> model, PoseStack pose, int light) {
        float age = Sorrow.age(entity, partialTick);
        if (age >= 0) act(rig(model), age, pose, light);
    }

    /** The same for GeckoLib and AzureLib. */
    public static void actGeo(Entity entity, float partialTick, Object model, PoseStack pose, int light) {
        float age = Sorrow.age(entity, partialTick);
        if (age >= 0) act(Sorrow.rig(model, () -> GeoBones.rig(model)), age, pose, light);
    }

    /** A second model over the first, like the clothes of a drowned. */
    public static void actAgain(Entity entity, EntityModel<?> model) {
        float age = Sorrow.age(entity, Draw.partialTick());
        if (age >= 0) Sorrow.act(rig(model), age, null);
    }

    private static Rig rig(EntityModel<?> model) {
        return Sorrow.rig(model, () -> PartBones.rig(model, model instanceof HierarchicalModel<?> h ? h.root() : null));
    }

    private static void act(Rig rig, float age, PoseStack pose, int light) {
        Mesh mesh = new Mesh();
        if (!Sorrow.act(rig, age, mesh)) return;
        PROPS.add(new Prop(mesh, copy(pose), light));
    }

    private static PoseStack.Pose copy(PoseStack pose) {
        PoseStack own = new PoseStack();
        own.last().pose().set(pose.last().pose());
        own.last().normal().set(pose.last().normal());
        return own.last();
    }

    /** The monster is drawn. If its renderer never came by, the scene is played around its hitbox. */
    public static void finish(Entity entity, double x, double y, double z, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = Sorrow.age(entity, partialTick);
        if (age >= 0 && !Sorrow.acted() && entity instanceof LivingEntity mob) {
            pose.pushPose();
            pose.translate(x, y, z);
            pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partialTick, mob.yBodyRotO, mob.yBodyRot)));
            Mesh mesh = new Mesh();
            Actor.act(mob.getBbWidth(), mob.getBbHeight(), mob.getEyeHeight(), age, mesh);
            PROPS.add(new Prop(mesh, copy(pose), light));
            pose.popPose();
        }
        if (PROPS.isEmpty()) return;
        var buffer = buffers.getBuffer(RenderType.entityTranslucent(Compat.id("textures/entity/scene.png")));
        for (Prop prop : PROPS) Draw.mesh(prop.mesh, prop.pose, buffer, prop.light);
        PROPS.clear();
    }

    /** The game dips an item that has been used and raises it again; a leaflet is only turned round. */
    public static boolean onlyShown(InteractionHand hand) {
        var player = Minecraft.getInstance().player;
        return player != null && player.getItemInHand(hand).getItem() == Hypergamy.leaflet;
    }

    public static void turnLeaflet(AbstractClientPlayer player, InteractionHand hand, ItemStack stack, PoseStack pose) {
        if (stack.getItem() != Hypergamy.leaflet) return;
        boolean right = (hand == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT);
        Matrix4f swing = Showing.swing(right ? 1 : -1);
        if (swing == null) return;
        pose.last().pose().mul(swing);
        pose.last().normal().mul(new org.joml.Matrix3f(swing));
    }
}
