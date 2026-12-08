package com.stockastic.marketdata.audit;

import com.stockastic.marketdata.config.CorrelationId;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

@Component
public class AuditRequestContext {
    private final ThreadLocal<JobContext> jobContext = new ThreadLocal<>();

    public void beginJob(UUID correlationId) {
        jobContext.set(new JobContext(correlationId, correlationId.toString(), correlationId.toString()));
    }

    public void clearJob() { jobContext.remove(); }

    public UUID correlationId() {
        if (jobContext.get() != null) return jobContext.get().correlationId();
        HttpServletRequest request = request();
        String value = request != null && request.getAttribute(CorrelationId.REQUEST_ATTRIBUTE) instanceof String id ? id : null;
        return parseOrGenerate(value);
    }

    public String traceId() {
        if (jobContext.get() != null) return jobContext.get().traceId();
        return headerOrFallback("X-Trace-Id", headerOrFallback("traceparent", correlationId().toString()));
    }

    public String requestId() {
        if (jobContext.get() != null) return jobContext.get().requestId();
        return headerOrFallback("X-Request-Id", UUID.randomUUID().toString());
    }

    public AuditActorType actorType() {
        if (jobContext.get() != null) return AuditActorType.JOB;
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) return AuditActorType.ANONYMOUS;
        boolean admin = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")
                || a.getAuthority().equals("ROLE_REVIEWER") || a.getAuthority().equals("SCOPE_ADMIN")
                || a.getAuthority().equals("SCOPE_REVIEWER"));
        return admin ? AuditActorType.ADMIN : AuditActorType.USER;
    }

    public UUID actorId() {
        if (jobContext.get() != null) return null;
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) return null;
        try { return UUID.fromString(authentication.getName()); } catch (IllegalArgumentException ignored) { return null; }
    }

    private HttpServletRequest request() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) return attributes.getRequest();
        return null;
    }

    private String headerOrFallback(String name, String fallback) {
        HttpServletRequest request = request();
        String value = request == null ? null : request.getHeader(name);
        return value == null || value.isBlank() || value.length() > 255 ? fallback : value;
    }

    private UUID parseOrGenerate(String value) {
        try { return UUID.fromString(value); } catch (Exception ignored) { return UUID.randomUUID(); }
    }

    private record JobContext(UUID correlationId, String traceId, String requestId) { }
}
