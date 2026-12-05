package com.robert.gallery.api;

import com.robert.gallery.dto.PaintingTranslationRequest;
import com.robert.gallery.dto.PaintingTranslationResponse;
import com.robert.gallery.service.PaintingTranslationService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/api/v1/admin/painting-translations")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed("ADMIN")
public class PaintingTranslationResource {

    @Inject
    PaintingTranslationService translations;

    @POST
    public PaintingTranslationResponse translate(
            @NotNull(message = "{error.request.required}") @Valid PaintingTranslationRequest request
    ) {
        return translations.translate(request);
    }
}
