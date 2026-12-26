package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.client.EntityRenderStateTiltAccess;
import com.ipoleksenko.oddhatch.client.SilhouetteStateAccess;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(EntityRenderState.class)
public class EntityRenderStateMixin implements SilhouetteStateAccess, EntityRenderStateTiltAccess {
    @Unique
    private boolean oddhatch$silhouette = false;
    @Unique private float oddhatch$selfPitch = 0.0f;
    @Unique private float oddhatch$selfRoll = 0.0f;
    @Unique private float oddhatch$selfPivotY = 0.0f;
    @Unique private float oddhatch$riderPitch = 0.0f;
    @Unique private float oddhatch$riderRoll = 0.0f;
    @Unique private float oddhatch$riderPivotY = 0.0f;
    @Unique private float oddhatch$entityScale = 1.0f;
    @Unique private boolean oddhatch$hiddenFirstPerson = false;

    @Override
    public boolean oddhatch$isSilhouette() {
        return this.oddhatch$silhouette;
    }

    @Override
    public void oddhatch$setSilhouette(boolean silhouette) {
        this.oddhatch$silhouette = silhouette;
    }

    @Override public float oddhatch$getSelfPitch() { return this.oddhatch$selfPitch; }
    @Override public float oddhatch$getSelfRoll() { return this.oddhatch$selfRoll; }
    @Override public float oddhatch$getSelfPivotY() { return this.oddhatch$selfPivotY; }
    @Override
    public void oddhatch$setSelfTilt(float pitch, float roll, float pivotY) {
        this.oddhatch$selfPitch = pitch;
        this.oddhatch$selfRoll = roll;
        this.oddhatch$selfPivotY = pivotY;
    }

    @Override public float oddhatch$getRiderPitch() { return this.oddhatch$riderPitch; }
    @Override public float oddhatch$getRiderRoll() { return this.oddhatch$riderRoll; }
    @Override public float oddhatch$getRiderPivotY() { return this.oddhatch$riderPivotY; }
    @Override
    public void oddhatch$setRiderTilt(float pitch, float roll, float pivotY) {
        this.oddhatch$riderPitch = pitch;
        this.oddhatch$riderRoll = roll;
        this.oddhatch$riderPivotY = pivotY;
    }

    @Override public float oddhatch$getEntityScale() { return this.oddhatch$entityScale; }
    @Override public void oddhatch$setEntityScale(float scale) { this.oddhatch$entityScale = scale; }
    @Override public boolean oddhatch$isHiddenFirstPerson() { return this.oddhatch$hiddenFirstPerson; }
    @Override public void oddhatch$setHiddenFirstPerson(boolean hidden) { this.oddhatch$hiddenFirstPerson = hidden; }
}
