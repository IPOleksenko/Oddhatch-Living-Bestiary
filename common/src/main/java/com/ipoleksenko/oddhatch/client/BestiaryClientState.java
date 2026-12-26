package com.ipoleksenko.oddhatch.client;

import com.ipoleksenko.oddhatch.book.BestiaryPlayerStats;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Client-side cache of the local player's Living Bestiary statistics synced from server.
 */
public final class BestiaryClientState {
    private static volatile Map<String, BestiaryPlayerStats> stats = new LinkedHashMap<>();

    private BestiaryClientState() {
    }

    public static void applySync(Map<String, BestiaryPlayerStats> incoming) {
        Map<String, BestiaryPlayerStats> copy = new LinkedHashMap<>();
        if (incoming != null) {
            incoming.forEach((k, v) -> copy.put(k, v.copy()));
        }
        stats = copy;
    }

    public static Map<String, BestiaryPlayerStats> getStats() {
        return Collections.unmodifiableMap(stats);
    }

    public static BestiaryPlayerStats getStatsFor(String entityId) {
        return stats.getOrDefault(entityId, new BestiaryPlayerStats());
    }
}
