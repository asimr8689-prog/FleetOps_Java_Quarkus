package com.fleetops.common;

import jakarta.ws.rs.core.Response;

/**
 * Base unchecked exception for all domain-level API errors.
 * Carries the HTTP status that {@link GlobalExceptionMapper} should translate it to.
 */
public class ApiException extends RuntimeException {

    private final Response.Status status;
    private final String errorCode;

    public ApiException(Response.Status status, String errorCode, String message) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    public static ApiException notFound(String entity, Object id) {
        return new ApiException(Response.Status.NOT_FOUND, "NOT_FOUND", entity + " " + id + " was not found");
    }

    public static ApiException conflict(String errorCode, String message) {
        return new ApiException(Response.Status.CONFLICT, errorCode, message);
    }

    public static ApiException badRequest(String message) {
        return new ApiException(Response.Status.BAD_REQUEST, "BAD_REQUEST", message);
    }

    public static ApiException forbidden(String message) {
        return new ApiException(Response.Status.FORBIDDEN, "FORBIDDEN", message);
    }

    public static ApiException unauthorized(String message) {
        return new ApiException(Response.Status.UNAUTHORIZED, "UNAUTHORIZED", message);
    }

    public Response.Status getStatus() {
        return status;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
