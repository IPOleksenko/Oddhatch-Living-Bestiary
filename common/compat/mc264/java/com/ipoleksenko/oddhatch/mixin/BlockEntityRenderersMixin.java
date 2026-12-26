package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.OddhatchCommon;
import com.ipoleksenko.oddhatch.client.StrangeEggBlockEntityRenderer;
import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.Map;

/**
 * Registers StrangeEggBlockEntityRenderer inside {@code createEntityRenderers} on MC 26.4+ (Fabric & Forge).
 * Runs after mods register their {@link BlockEntityType}s, wrapping the returned ImmutableMap.
 */
@Mixin(BlockEntityRenderers.class)
public abstract class BlockEntityRenderersMixin {
    @Inject(method = "createEntityRenderers", at = @At("RETURN"), cancellable = true)
    private static void oddhatch$registerEggRenderer(
        BlockEntityRendererProvider.Context context,
        CallbackInfoReturnable<Map<BlockEntityType<?>, BlockEntityRenderer<?, ?>>> cir
    ) {
        if (OddhatchRegistry.STRANGE_EGG_BE_TYPE == null) {
            OddhatchCommon.LOGGER.warn("[Oddhatch] STRANGE_EGG_BE_TYPE was null in createEntityRenderers!");
            return;
        }
        Map<BlockEntityType<?>, BlockEntityRenderer<?, ?>> mutable = new HashMap<>(cir.getReturnValue());
        mutable.put(OddhatchRegistry.STRANGE_EGG_BE_TYPE, new StrangeEggBlockEntityRenderer(context));
        if (OddhatchRegistry.INCUBATOR_BE_TYPE != null) {
            mutable.put(OddhatchRegistry.INCUBATOR_BE_TYPE, new com.ipoleksenko.oddhatch.client.IncubatorBlockEntityRenderer(context));
        }
        if (OddhatchRegistry.ADVANCED_INCUBATOR_BE_TYPE != null) {
            mutable.put(OddhatchRegistry.ADVANCED_INCUBATOR_BE_TYPE, new com.ipoleksenko.oddhatch.client.AdvancedIncubatorBlockEntityRenderer(context));
        }
        cir.setReturnValue(mutable);
        OddhatchCommon.LOGGER.info("[Oddhatch] Registered StrangeEgg & Incubator BlockEntityRenderers!");
    }
}
