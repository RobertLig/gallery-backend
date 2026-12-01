package com.robert.gallery.api;

import com.robert.gallery.dto.AuctionResponse;
import com.robert.gallery.service.AuctionService;
import com.robert.gallery.service.AdminAuditService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.util.UUID;

@Path("/api/v1/admin/paintings/{paintingId}/auction")
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed("ADMIN")
public class AdminAuctionResource {

    @Inject
    AuctionService auctionService;

    @Inject
    AdminAuditService audit;

    @Inject
    JsonWebToken principal;

    @POST
    public AuctionResponse start(@PathParam("paintingId") UUID paintingId) {
        AuctionResponse auction = auctionService.start(paintingId);
        audit.record(principal.getSubject(), "AUCTION_STARTED", "AUCTION", auction.id());
        return auction;
    }
}
