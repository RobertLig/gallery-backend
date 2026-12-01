package com.robert.gallery.api.error;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.jboss.logging.Logger;

/**
 * Catch-all exception mapper for Throwable (Error, RuntimeException not caught by other mappers).
 * This ensures no unhandled exception escapes without a proper JSON response.
 */
@Provider
public class ThrowableExceptionMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOG = Logger.getLogger(ThrowableExceptionMapper.class);

    @Override
    public Response toResponse(Throwable throwable) {
        LOG.errorf(throwable, "Unhandled Throwable: %s - %s",
                throwable.getClass().getName(), throwable.getMessage());
        ApiError error = ApiError.of(
                "error.internal",
                "An unexpected error occurred. (" + throwable.getClass().getSimpleName() + ")"
        );
        return Response.status(Response.Status.INTERNAL_SERVER_ERROR).entity(error).build();
    }
}
