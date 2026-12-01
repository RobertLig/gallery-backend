package com.robert.gallery.api;

import com.robert.gallery.dto.AdminOrderResponse;
import com.robert.gallery.dto.PageResponse;
import com.robert.gallery.service.AdminAuditService;
import com.robert.gallery.service.CheckoutOrderService;
import com.robert.gallery.service.CheckoutService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.util.UUID;

@Path("/api/v1/admin/orders")
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed("ADMIN")
public class AdminOrderResource {

    @Inject
    CheckoutOrderService orders;

    @Inject
    CheckoutService checkout;

    @Inject
    AdminAuditService audit;

    @Inject
    JsonWebToken principal;

    @GET
    public PageResponse<AdminOrderResponse> list(
            @QueryParam("page") Integer page,
            @QueryParam("size") Integer size
    ) {
        return orders.getAdminOrders(page == null ? 0 : page, size == null ? 20 : size);
    }

    @POST
    @Path("/{id}/pickup/ready")
    public Response markReadyForCollection(@PathParam("id") UUID id) {
        orders.markReadyForCollection(id);
        audit.record(principal.getSubject(), "PICKUP_READY", "ORDER", id);
        return Response.noContent().build();
    }

    @POST
    @Path("/{id}/pickup/collected")
    public Response markCollected(@PathParam("id") UUID id) {
        orders.markCollected(id);
        audit.record(principal.getSubject(), "PICKUP_COLLECTED", "ORDER", id);
        return Response.noContent().build();
    }

    @POST
    @Path("/{id}/refund")
    public Response refund(@PathParam("id") UUID id) {
        checkout.refundOrder(id);
        audit.record(principal.getSubject(), "ORDER_REFUND_REQUESTED", "ORDER", id);
        return Response.noContent().build();
    }
}
