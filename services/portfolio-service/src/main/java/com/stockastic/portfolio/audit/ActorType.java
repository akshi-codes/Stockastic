package com.stockastic.portfolio.audit;


/**
 * Represents the possible types of actors in an audit event.
 *
 * Possible values include:
 * - USER: A regular user.
 * - ADMIN: An administrative user.
 * - SERVICE: A service acting on behalf of a user or system.
 * - SYSTEM: The system itself.
 * - JOB: A scheduled job or background task.
 * - PROVIDER: An external provider or third-party service.
 * - ANONYMOUS: An anonymous actor.
 * - UNKNOWN: An unknown actor type.
 *
 * @enum ActorType
 * @brief Enumerates the possible types of actors in an audit event.
 */
public enum ActorType {
    USER,
    ADMIN,
    SERVICE,
    SYSTEM,
    JOB,
    PROVIDER,
    ANONYMOUS,
    UNKNOWN
}
