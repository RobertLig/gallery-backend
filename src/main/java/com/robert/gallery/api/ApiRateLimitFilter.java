package com.robert.gallery.api;

import com.robert.gallery.api.error.ApiError;
import com.robert.gallery.i18n.MessageService;
import com.robert.gallery.service.ApiRateLimitService;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import io.vertx.ext.web.RoutingContext;
import org.jboss.logging.Logger;

import java.io.IOException;
import java.sql.SQLException;

@Provider
@Priority(Priorities.USER)
public class ApiRateLimitFilter implements ContainerRequestFilter {

    private static final Logger LOG = Logger.getLogger(ApiRateLimitFilter.class);

    @Inject
    ApiRateLimitService limits;

    @Inject
    MessageService messages;

    @Inject
    RoutingContext routingContext;

    @Context
    HttpHeaders headers;

    @Override
    public void filter(ContainerRequestContext request) throws IOException {
        String path = request.getUriInfo().getPath();
        Rule rule = ruleFor(request.getMethod(), path.startsWith("/") ? path.substring(1) : path);
        if (rule == null) {
            return;
        }
        String clientAddress = routingContext.request().remoteAddress().hostAddress();
        if (clientAddress == null || clientAddress.isBlank()) {
            LOG.error("Could not determine client address for rate-limited endpoint");
            abortUnavailable(request);
            return;
        }
        try {
            var result = limits.consume(rule.scope, clientAddress, rule.maxRequests, rule.windowSeconds);
            if (!result.allowed()) {
                request.abortWith(Response.status(429)
                        .header("Retry-After", result.retryAfterSeconds())
                        .entity(ApiError.of(
                                "error.rate-limit.exceeded",
                                messages.get("error.rate-limit.exceeded", headers)
                        ))
                        .build());
            }
        } catch (SQLException exception) {
            LOG.error("Could not apply API rate limit", exception);
            abortUnavailable(request);
        }
    }

    private Rule ruleFor(String method, String path) {
        if (!"POST".equals(method)) {
            return null;
        }
        if ("api/v1/auth/google".equals(path)) {
            return new Rule("google-login", limits.authRequests(), limits.authWindowSeconds());
        }
        if (path.matches("api/v1/auctions/[^/]+/bids")) {
            return new Rule("auction-bids", limits.bidRequests(), limits.bidWindowSeconds());
        }
        if ("/api/v1/checkout/cart".equals(path)
                || path.matches("api/v1/auctions/[^/]+/checkout")
                || path.matches("api/v1/checkout/orders/[^/]+/session")) {
            return new Rule("checkout", limits.checkoutRequests(), limits.checkoutWindowSeconds());
        }
        return null;
    }

    private void abortUnavailable(ContainerRequestContext request) {
        request.abortWith(Response.status(Response.Status.SERVICE_UNAVAILABLE)
                .entity(ApiError.of(
                        "error.rate-limit.unavailable",
                        messages.get("error.rate-limit.unavailable", headers)
                ))
                .build());
    }

    private record Rule(String scope, int maxRequests, int windowSeconds) {
    }
}
