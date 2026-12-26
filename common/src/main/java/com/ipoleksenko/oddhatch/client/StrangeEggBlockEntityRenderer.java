package com.ipoleksenko.oddhatch.client;

import com.ipoleksenko.oddhatch.core.egg.EggTextureResolver;
import com.ipoleksenko.oddhatch.core.egg.StrangeEggBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/**
 * Dynamic BlockEntityRenderer for the single {@code StrangeEggBlock}.
 * Renders a sculpted 3D egg mesh using the exact texture key resolved by {@link EggTextureResolver}
 * (API/datapack texture, built-in boss texture, or default Odd Egg texture).
 * Uses Minecraft 26.x {@code BlockEntityRenderState} + {@code SubmitNodeCollector} pipeline.
 */
public class StrangeEggBlockEntityRenderer implements BlockEntityRenderer<StrangeEggBlockEntity, StrangeEggBlockEntityRenderer.EggRenderState> {
    public static final class EggRenderState extends BlockEntityRenderState {
        public Identifier texture = Identifier.fromNamespaceAndPath("oddhatch", "textures/block/odd_egg_default.png");
        public float wobbleRadians = 0.0f;
    }

    public StrangeEggBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public EggRenderState createRenderState() {
        return new EggRenderState();
    }

    @Override
    public void extractRenderState(
        StrangeEggBlockEntity be,
        EggRenderState state,
        float partialTick,
        Vec3 cameraPos,
        ModelFeatureRenderer.CrumblingOverlay crumblingOverlay
    ) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, cameraPos, crumblingOverlay);
        be.advanceClientTick();
        state.texture = EggTextureClientResolver.resolveBlockTexture(be.getEggData().textureKey());
        float progress = be.getEggData().progressFraction();
        if (progress >= 0.7f) {
            float intensity = (progress - 0.7f) / 0.3f * 0.14f;
            state.wobbleRadians = (float) Math.sin((be.getClientTickCounter() + partialTick) * 0.45f) * intensity;
        } else {
            state.wobbleRadians = 0.0f;
        }
    }

    @Override
    public void submit(EggRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        poseStack.pushPose();
        if (state.wobbleRadians != 0.0f) {
            poseStack.translate(0.5, 0.0, 0.5);
            com.ipoleksenko.oddhatch.compat.VersionCompat.rotatePoseZ(poseStack, state.wobbleRadians);
            poseStack.translate(-0.5, 0.0, -0.5);
        }
        int light = state.lightCoords;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(state.texture), (pose, consumer) ->
            emitEggModel(pose, consumer, light)
        );
        poseStack.popPose();
    }

    /**
     * Cute, plump, integer-aligned Minecraft voxel egg ({@code 8×10×8} px, rounded base & crown).
     * Maps the {@code 16×16} shell texture continuously from bottom shadow to top highlight
     * instead of repeating the full texture per layer.
     */
    static void emitEggModel(PoseStack.Pose pose, VertexConsumer vc, int light) {
        // Rounded base sitting neatly on the ground (6×2×6)
        emitEggBox(pose, vc, 5f, 0f, 5f, 11f, 2f, 11f, light);
        // Plump baby-egg belly (8×5×8)
        emitEggBox(pose, vc, 4f, 2f, 4f, 12f, 7f, 12f, light);
        // Soft rounded shoulder (6×2×6)
        emitEggBox(pose, vc, 5f, 7f, 5f, 11f, 9f, 11f, light);
        // Cute small crown cap (4×1×4)
        emitEggBox(pose, vc, 6f, 9f, 6f, 10f, 10f, 10f, light);
    }

    private static void emitEggBox(PoseStack.Pose pose, VertexConsumer vc, float x0p, float y0p, float z0p, float x1p, float y1p, float z1p, int light) {
        float x0 = x0p / 16f, y0 = y0p / 16f, z0 = z0p / 16f;
        float x1 = x1p / 16f, y1 = y1p / 16f, z1 = z1p / 16f;

        // Continuous UV coordinates spanning the single egg silhouette (width 4..12 -> u 0..1, height 0..10 -> v 1..0)
        float ux0 = (x0p - 4f) / 8f, ux1 = (x1p - 4f) / 8f;
        float uz0 = (z0p - 4f) / 8f, uz1 = (z1p - 4f) / 8f;
        float vTop = 1f - y1p / 10f;
        float vBot = 1f - y0p / 10f;

        // North (-Z)
        quadUv(pose, vc, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, ux1, vBot, ux0, vTop, 0, 0, -1, light);
        // South (+Z)
        quadUv(pose, vc, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, ux0, vBot, ux1, vTop, 0, 0, 1, light);
        // West (-X)
        quadUv(pose, vc, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, uz0, vBot, uz1, vTop, -1, 0, 0, light);
        // East (+X)
        quadUv(pose, vc, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, uz1, vBot, uz0, vTop, 1, 0, 0, light);
        // Up (+Y): smooth top highlight band so crown & shoulder shelves stay clean
        float capV0 = 0.02f + uz0 * 0.14f;
        float capV1 = 0.02f + uz1 * 0.14f;
        quadUv(pose, vc, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, ux0, capV1, ux1, capV0, 0, 1, 0, light);
        // Down (-Y): subtle lower shell band so the tucked-in underside matches the base shadow
        float botV0 = 0.82f + uz0 * 0.16f;
        float botV1 = 0.82f + uz1 * 0.16f;
        quadUv(pose, vc, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, ux0, botV0, ux1, botV1, 0, -1, 0, light);
    }

    static void emitBox(PoseStack.Pose pose, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int light) {
        // North (-Z)
        quadUv(pose, vc, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 1f, 1f, 0f, 0, 0, -1, light);
        // South (+Z)
        quadUv(pose, vc, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 1f, 1f, 0f, 0, 0, 1, light);
        // West (-X)
        quadUv(pose, vc, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, 0f, 1f, 1f, 0f, -1, 0, 0, light);
        // East (+X)
        quadUv(pose, vc, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 0f, 1f, 1f, 0f, 1, 0, 0, light);
        // Up (+Y)
        quadUv(pose, vc, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 1f, 0f, 0, 1, 0, light);
        // Down (-Y)
        quadUv(pose, vc, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, 1f, 1f, 0f, 0, -1, 0, light);
    }

    private static void quadUv(
        PoseStack.Pose pose, VertexConsumer vc,
        float ax, float ay, float az,
        float bx, float by, float bz,
        float cx, float cy, float cz,
        float dx, float dy, float dz,
        float u0, float vBot, float u1, float vTop,
        float nx, float ny, float nz,
        int light
    ) {
        vc.addVertex(pose, ax, ay, az).setColor(255, 255, 255, 255).setUv(u0, vBot).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, bx, by, bz).setColor(255, 255, 255, 255).setUv(u1, vBot).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, cx, cy, cz).setColor(255, 255, 255, 255).setUv(u1, vTop).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, dx, dy, dz).setColor(255, 255, 255, 255).setUv(u0, vTop).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
