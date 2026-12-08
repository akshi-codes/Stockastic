package com.stockastic.portfolio.audit;

import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Component;
import com.stockastic.portfolio.repository.SqlConstants;
import java.time.Instant;
import java.util.UUID;

/** Append-only persistence boundary; update and delete operations are intentionally absent. */
@Component
@Profile("database")
public interface AuditLogRepository extends Repository<AuditLogEntity, UUID> {

    AuditLogEntity save(AuditLogEntity entity);

    @Query(SqlConstants.AUDIT_LOG_SEARCH_QUERY)
    Page<AuditLogEntity> search(
            @Param("fromTime") Instant fromTime,
            @Param("toTime") Instant toTime,
            @Param("correlationId") UUID correlationId,
            @Param("entityType") String entityType,
            @Param("entityId") UUID entityId,
            @Param("actorId") UUID actorId,
            @Param("reasonCode") String reasonCode,
            Pageable pageable);
}
