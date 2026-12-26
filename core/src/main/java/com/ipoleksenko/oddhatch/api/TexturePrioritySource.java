package com.ipoleksenko.oddhatch.api;

/**
 * Priority level indicating which source selected an egg texture.
 */
public enum TexturePrioritySource {
    /** Priority 1 (highest): custom override supplied via public API or datapack JSON. */
    CUSTOM_API_OR_DATAPACK(1),
    /** Priority 2: built-in texture for standard vanilla bosses. */
    VANILLA_BOSS_BUILTIN(2),
    /** Priority 3 (fallback): default Odd Egg texture. */
    DEFAULT_BASE(3);

    private final int rank;

    TexturePrioritySource(int rank) {
        this.rank = rank;
    }

    public int getRank() {
        return rank;
    }
}
