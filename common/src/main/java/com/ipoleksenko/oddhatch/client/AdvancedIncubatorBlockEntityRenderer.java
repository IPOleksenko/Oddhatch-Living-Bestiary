package com.ipoleksenko.oddhatch.client;

import com.ipoleksenko.oddhatch.compat.VersionCompat;
import com.ipoleksenko.oddhatch.content.incubator.AdvancedIncubatorBlockEntity;
import com.ipoleksenko.oddhatch.core.egg.EggTextureResolver;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/**
 * Renders the floating 3D Odd Egg inside {@code oddhatch:advanced_incubator}.
 */
public class AdvancedIncubatorBlockEntityRenderer implements BlockEntityRenderer<AdvancedIncubatorBlockEntity, AdvancedIncubatorBlockEntityRenderer.AdvState> {
    public static final class AdvState extends BlockEntityRenderState {
        public boolean hasEgg = false;
        public Identifier texture = Identifier.fromNamespaceAndPath("oddhatch", "textures/block/odd_egg_default.png");
        public float wobbleRadians = 0.0f;
        public float bobY = 0.0f;
    }

    public AdvancedIncubatorBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public AdvState createRenderState() {
        return new AdvState();
    }

    @Override
    public void extractRenderState(
        AdvancedIncubatorBlockEntity be,
        AdvState state,
        float partialTick,
        Vec3 cameraPos,
        ModelFeatureRenderer.CrumblingOverlay crumblingOverlay
    ) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, cameraPos, crumblingOverlay);
        be.advanceClientTick();
        state.hasEgg = be.hasEgg();
        if (state.hasEgg && be.getEggData() != null) {
            String texPath = EggTextureResolver.toBlockTextureResourcePath(be.getEggData().textureKey());
            state.texture = Identifier.parse(texPath.replace(":block/", ":textures/block/") + ".png");
            float t = be.getClientTickCounter() + partialTick;
            state.bobY = (float) Math.sin(t * (be.isBurningActive() ? 0.16f : 0.08f)) * 0.02f;
            state.wobbleRadians = (float) Math.sin(t * (be.isBurningActive() ? 0.35f : 0.16f)) * (be.isBurningActive() ? 0.09f : 0.055f);
        }
    }

    @Override
    public void submit(AdvState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        if (!state.hasEgg) return;
        poseStack.pushPose();
        poseStack.translate(0.5, 0.25 + state.bobY, 0.5);
        VersionCompat.rotatePoseZ(poseStack, state.wobbleRadians);
        poseStack.scale(0.84f, 0.84f, 0.84f);
        poseStack.translate(-0.5, 0.0, -0.5);

        int light = state.lightCoords;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(state.texture), (pose, consumer) ->
            StrangeEggBlockEntityRenderer.emitEggModel(pose, consumer, light)
        );
        poseStack.popPose();
    }
}
