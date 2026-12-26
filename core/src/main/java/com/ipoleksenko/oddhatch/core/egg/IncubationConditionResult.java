package com.ipoleksenko.oddhatch.core.egg;

/**
 * Evaluated incubation habitat result with speed multiplier ({@code 0.10} in poor conditions, up to {@code 2.0+} optimal).
 */
public record IncubationConditionResult(
    Rating rating,
    double speedMultiplier,
    String conditionId,
    String hintKey,
    String detail
) {
    public enum Rating {
        OPTIMAL("optimal"),
        GOOD("good"),
        POOR("poor");

        private final String serialized;

        Rating(String serialized) {
            this.serialized = serialized;
        }

        public String getSerialized() {
            return serialized;
        }
    }
}
