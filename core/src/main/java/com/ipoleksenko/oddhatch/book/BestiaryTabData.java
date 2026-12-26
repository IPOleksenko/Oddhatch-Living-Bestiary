package com.ipoleksenko.oddhatch.book;

import java.util.List;

/**
 * Dynamic mod tab grouping entries sharing the same {@code modId}. Empty tabs are never created.
 */
public record BestiaryTabData(
    String modId,
    List<BestiaryEntryData> entries
) {
    public BestiaryTabData {
        entries = entries == null ? List.of() : List.copyOf(entries);
    }
}
