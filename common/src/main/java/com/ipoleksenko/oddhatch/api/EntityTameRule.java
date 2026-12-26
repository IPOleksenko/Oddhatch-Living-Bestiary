package com.ipoleksenko.oddhatch.api;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Full runtime entity rule combining declarative {@link EntityTameRuleData} (shared with JSON datapacks)
 * with Java hooks ({@link CustomAcquisitionRule} and {@code onHatch} callback).
 */
public final class EntityTameRule {
    private final EntityTameRuleData data;
    private final CustomAcquisitionRule acquisitionHandler;
    private final Consumer<HatchContext> onHatchCallback;

    public EntityTameRule(
        EntityTameRuleData data,
        CustomAcquisitionRule acquisitionHandler,
        Consumer<HatchContext> onHatchCallback
    ) {
        this.data = Objects.requireNonNull(data, "data");
        this.acquisitionHandler = acquisitionHandler == null ? CustomAcquisitionRule.noop() : acquisitionHandler;
        this.onHatchCallback = onHatchCallback;
    }

    public EntityTameRuleData data() {
        return data;
    }

    public CustomAcquisitionRule acquisitionHandler() {
        return acquisitionHandler;
    }

    public Consumer<HatchContext> onHatchCallback() {
        return onHatchCallback;
    }

    public void fireOnHatch(HatchContext context) {
        if (onHatchCallback != null) {
            onHatchCallback.accept(context);
        }
    }

    public static EntityTameRule fromData(EntityTameRuleData data) {
        return new EntityTameRule(data, null, null);
    }

    public static EntityTameRule merge(EntityTameRule existing, EntityTameRule incoming) {
        if (existing == null) return incoming;
        if (incoming == null) return existing;
        EntityTameRuleData mergedData = EntityTameRuleData.merge(existing.data, incoming.data);
        CustomAcquisitionRule handler = incoming.acquisitionHandler != null && incoming.acquisitionHandler != CustomAcquisitionRule.noop()
            ? incoming.acquisitionHandler : existing.acquisitionHandler;
        Consumer<HatchContext> mergedOnHatch;
        if (existing.onHatchCallback == null) {
            mergedOnHatch = incoming.onHatchCallback;
        } else if (incoming.onHatchCallback == null) {
            mergedOnHatch = existing.onHatchCallback;
        } else {
            mergedOnHatch = ctx -> {
                existing.onHatchCallback.accept(ctx);
                incoming.onHatchCallback.accept(ctx);
            };
        }
        return new EntityTameRule(mergedData, handler, mergedOnHatch);
    }
}
