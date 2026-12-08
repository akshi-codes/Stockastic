package com.stockastic.portfolio.audit;

import com.stockastic.portfolio.constants.PortfolioServiceConstants;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Resolves the audit correlation context for the current HTTP request.
 * This includes extracting or generating the correlation ID, trace ID, and request ID.
 *
 * @author Nitya Aishwarya Chitra
 * @version 1.0
 */
@Component
public class AuditCorrelationContextResolver {

    private static final Pattern OPAQUE_ID = Pattern.compile("^[A-Za-z0-9._:-]{1,255}$");

    /**
     * Resolves the current audit correlation context from the HTTP request headers or MDC.
     * If the headers or MDC values are not present or invalid, new identifiers are generated.
     * @return the resolved AuditCorrelationContext containing the correlation ID, trace ID, and request ID
     */
    public AuditCorrelationContext current() {
        HttpServletRequest request = currentRequest();
        String correlation = firstNonBlank(
                header(request, PortfolioServiceConstants.X_CORRELATION_ID_HEADER),
                MDC.get("correlationId"));
        String trace = firstNonBlank(
                header(request, PortfolioServiceConstants.X_TRACE_ID_HEADER),
                MDC.get("traceId"));
        String requestId = firstNonBlank(
                header(request, PortfolioServiceConstants.X_REQUEST_ID_HEADER),
                MDC.get("requestId"));
        return new AuditCorrelationContext(parseUuidOrNew(correlation), safeOpaqueOrNew(trace), safeOpaqueOrNew(requestId));
    }

    /**
     * Retrieves the current HTTP servlet request from the request context holder.
     * @return the current HTTP servlet request, or null if not available
     */
    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest();
        }
        return null;
    }

    /**
     * Retrieves the value of the specified header from the HTTP request.
     *
     * @param request the HTTP servlet request from which to retrieve the header
     * @param name the name of the header to retrieve
     * @return the value of the specified header, or null if the request is null or the header is not present
     */
    private String header(HttpServletRequest request, String name) {
        return request == null ? null : request.getHeader(name);
    }

    /**
     * Returns the first non-blank string among the two provided values.
     * If the first string is non-blank, it is returned; otherwise, the second string is returned.
     *
     * @param first the first string to check
     * @param second the second string to check if the first is blank
     * @return the first non-blank string, or the second string if the first is blank
     */
    private String firstNonBlank(String first, String second) {
        return first != null && !first.isBlank() ? first : second;
    }

    /**
     * Parses the given string as a UUID. If the string is null or invalid, a new UUID is generated.
     *
     * @param value the string to parse as a UUID
     * @return the parsed UUID, or a newly generated UUID if the input is null or invalid
     */
    private UUID parseUuidOrNew(String value) {
        try {
            return value == null ? UUID.randomUUID() : UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            return UUID.randomUUID();
        }
    }

    /**
     * Returns the given value if it is non-null and matches the opaque ID pattern; otherwise, generates a new UUID string.
     *
     * @param value the value to check
     * @return the original value if valid, or a newly generated UUID string if the value is null or invalid
     */
    private String safeOpaqueOrNew(String value) {
        return value != null && OPAQUE_ID.matcher(value).matches() ? value : UUID.randomUUID().toString();
    }
}
