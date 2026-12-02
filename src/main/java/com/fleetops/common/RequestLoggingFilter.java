package com.fleetops.common;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;
import org.jboss.logging.Logger;
import org.jboss.logging.MDC;

import java.util.UUID;

/** Structured request logging: assigns a request id, logs method/path/status/duration via MDC. */
@Provider
@Priority(Priorities.HEADER_DECORATOR)
public class RequestLoggingFilter implements ContainerRequestFilter, ContainerResponseFilter {

    private static final Logger LOG = Logger.getLogger("com.fleetops.http");
    private static final String START_TIME_PROPERTY = "request.startTime";

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String requestId = UUID.randomUUID().toString();
        MDC.put("requestId", requestId);
        requestContext.setProperty(START_TIME_PROPERTY, System.currentTimeMillis());
        requestContext.setProperty("requestId", requestId);
    }

    @Override
    public void filter(ContainerRequestContext requestContext, ContainerResponseContext responseContext) {
        Long start = (Long) requestContext.getProperty(START_TIME_PROPERTY);
        long durationMs = start != null ? System.currentTimeMillis() - start : -1;
        LOG.infof("%s %s -> %d (%dms)", requestContext.getMethod(), requestContext.getUriInfo().getPath(),
                responseContext.getStatus(), durationMs);
        MDC.remove("requestId");
    }
}
