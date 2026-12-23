package com.example.eventplatform.errors;

import jakarta.resource.ResourceException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.JDBCConnectionException;

import java.util.logging.Level;
import java.util.logging.Logger;

/** Turns every exception into an {@link com.example.eventplatform.model.dto.ErrorDTO}. Details go to the log only. */
@Provider
public class GlobalExceptionMapper implements ExceptionMapper<Throwable> {
    private static final Logger LOG = Logger.getLogger(GlobalExceptionMapper.class.getName());

    @Override
    public Response toResponse(Throwable exception) {
        // Transactions wrap the original exception.
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            switch (cause) {
                case ApiException e -> {
                    return e.toResponse();
                }
                case ConstraintViolationException ignored -> {
                    // Services check first, so this only happens when two requests collide.
                    return new ApiException(ErrorCode.CONFLICT).toResponse();
                }
                // The second one comes from the connection pool.
                case JDBCConnectionException e -> {
                    return unavailable(e);
                }
                case ResourceException e -> {
                    return unavailable(e);
                }
                default -> {
                    // Look at what caused it.
                }
            }
        }
        if (exception instanceof WebApplicationException e && e.getResponse().getStatus() < 500) {
            int status = e.getResponse().getStatus();
            return new ApiException(ErrorCode.forStatus(status)).toResponse(status);
        }
        LOG.log(Level.SEVERE, "Request failed", exception);
        return new ApiException(ErrorCode.SERVER_ERROR).toResponse();
    }

    private static Response unavailable(Exception exception) {
        LOG.log(Level.SEVERE, "The database is not available", exception);
        return new ApiException(ErrorCode.UNAVAILABLE).toResponse();
    }
}
