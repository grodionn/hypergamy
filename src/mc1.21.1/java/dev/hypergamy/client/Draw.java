package dev.hypergamy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;

final class Draw {
    private Draw() {}

    static float partialTick() { return net.minecraft.client.Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false); }

    static void mesh(Mesh mesh, PoseStack.Pose pose, VertexConsumer out, int light) {
        mesh.draw((x, y, z, u, v, argb, nx, ny, nz, bright) ->
                out.addVertex(pose, x, y, z).setColor(argb).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(bright ? LightTexture.FULL_BRIGHT : light).setNormal(pose, nx, ny, nz));
    }
}
