package com.stockastic.portfolio.audit;

import java.util.UUID;


/**
 * Represents the principal (actor) involved in an audit event.
 * This record encapsulates the details of the principal (actor) involved in an audit event.
 * @param actorType             the type of actor performing the action
 * @param actorId               the unique identifier of the actor
 */
public record AuditPrincipal(ActorType actorType, UUID actorId) {

    public boolean canReadAudit() {
        return actorType == ActorType.ADMIN || actorType == ActorType.SERVICE;
    }
}
