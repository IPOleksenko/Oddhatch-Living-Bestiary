package com.ipoleksenko.oddhatch.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.pip.GuiEntityRenderer;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Gives each entity PiP slot in a frame its own {@link GuiEntityRenderer} so screens with multiple
 * 3D mob previews (Living Bestiary, Creative Odd Egg) do not overwrite each other's offscreen texture.
 */
@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {
    @Unique
    private static final int ODDHATCH_MAX_ENTITY_PIPS = 32;

    @Shadow
    @Final
    private MultiBufferSource.BufferSource bufferSource;

    @Unique
    private final List<PictureInPictureRenderer<?>> oddhatch$entityPipPool = new ArrayList<>();

    @Unique
    private int oddhatch$entityPipCursor = 0;

    @Inject(method = "preparePictureInPicture", at = @At("HEAD"))
    private void oddhatch$resetEntityPipCursor(CallbackInfo ci) {
        this.oddhatch$entityPipCursor = 0;
    }

    @Redirect(
        method = "preparePictureInPictureState",
        at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;")
    )
    private Object oddhatch$poolEntityPipRenderer(Map<?, ?> map, Object key) {
        Object original = map.get(key);
        if (!(original instanceof GuiEntityRenderer)) {
            return original;
        }
        int idx = this.oddhatch$entityPipCursor++;
        if (idx == 0 || idx > ODDHATCH_MAX_ENTITY_PIPS) {
            return original;
        }
        int poolIdx = idx - 1;
        while (this.oddhatch$entityPipPool.size() <= poolIdx) {
            this.oddhatch$entityPipPool.add(
                new GuiEntityRenderer(this.bufferSource, Minecraft.getInstance().getEntityRenderDispatcher())
            );
        }
        return this.oddhatch$entityPipPool.get(poolIdx);
    }

    @Inject(method = "close", at = @At("RETURN"))
    private void oddhatch$closeEntityPipPool(CallbackInfo ci) {
        for (PictureInPictureRenderer<?> renderer : this.oddhatch$entityPipPool) {
            renderer.close();
        }
        this.oddhatch$entityPipPool.clear();
    }
}
