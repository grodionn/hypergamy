package dev.hypergamy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;

final class Draw {
    private Draw() {}

    static float partialTick() { return net.minecraft.client.Minecraft.getInstance().getFrameTime(); }

    static void mesh(Mesh mesh, PoseStack.Pose pose, VertexConsumer out, int light) {
        mesh.draw((x, y, z, u, v, argb, nx, ny, nz, bright) ->
                out.vertex(pose.pose(), x, y, z).color(argb).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                        .uv2(bright ? LightTexture.FULL_BRIGHT : light).normal(pose.normal(), nx, ny, nz).endVertex());
    }
}
