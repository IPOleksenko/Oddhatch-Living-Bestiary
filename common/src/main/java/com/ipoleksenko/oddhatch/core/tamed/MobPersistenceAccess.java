package com.ipoleksenko.oddhatch.core.tamed;

/**
 * Allows Oddhatch to release {@code Mob.persistenceRequired} when an untamed hatched baby
 * grows up without being tamed and reverts to normal wild behavior.
 */
public interface MobPersistenceAccess {
    void oddhatch$setPersistenceRequired(boolean required);
}
