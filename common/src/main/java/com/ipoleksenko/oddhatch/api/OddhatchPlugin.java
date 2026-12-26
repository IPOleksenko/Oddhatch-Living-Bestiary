package com.ipoleksenko.oddhatch.api;

/**
 * Optional plugin interface discovered on Fabric via the {@code "oddhatch"} entrypoint
 * and callable on Forge during common setup.
 */
@FunctionalInterface
public interface OddhatchPlugin {
    void registerRules();
}
