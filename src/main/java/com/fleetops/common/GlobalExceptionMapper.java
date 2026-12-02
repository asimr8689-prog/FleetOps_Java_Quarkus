package com.fleetops.common;

import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.jboss.logging.Logger;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Centralized exception handling: every thrown exception, expected or not,
 * is translated into a consistent JSON error envelope instead of leaking
 * a stack trace or a default container error page.
 */
@Provider
public class GlobalExceptionMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOG = Logger.getLogger(GlobalExceptionMapper.class);

    @Override
    public Response toResponse(Throwable exception) {
        if (exception instanceof ApiException apiException) {
            return build(apiException.getStatus(), apiException.getErrorCode(), apiException.getMessage(), null);
        }
        if (exception instanceof ConstraintViolationException cve) {
            List<String> violations = cve.getConstraintViolations().stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .collect(Collectors.toList());
            return build(Response.Status.BAD_REQUEST, "VALIDATION_ERROR", "Request validation failed", violations);
        }
        if (exception instanceof jakarta.ws.rs.NotFoundException) {
            return build(Response.Status.NOT_FOUND, "NOT_FOUND", "Resource not found", null);
        }
        if (exception instanceof jakarta.ws.rs.NotAuthorizedException) {
            return build(Response.Status.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required", null);
        }
        if (exception instanceof jakarta.ws.rs.ForbiddenException) {
            return build(Response.Status.FORBIDDEN, "FORBIDDEN", "You do not have permission to perform this action", null);
        }

        LOG.error("Unhandled exception", exception);
        return build(Response.Status.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred", null);
    }

    private Response build(Response.Status status, String code, String message, List<String> details) {
        ErrorResponse body = new ErrorResponse(Instant.now().toString(), status.getStatusCode(), code, message, details);
        return Response.status(status).type(MediaType.APPLICATION_JSON).entity(body).build();
    }

    public record ErrorResponse(String timestamp, int status, String code, String message, List<String> details) {
    }
}
