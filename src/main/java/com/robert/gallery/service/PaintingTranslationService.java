package com.robert.gallery.service;

import com.robert.gallery.api.error.DomainException;
import com.robert.gallery.client.MyMemoryClient;
import com.robert.gallery.dto.PaintingTranslationRequest;
import com.robert.gallery.dto.PaintingTranslationResponse;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.rest.client.inject.RestClient;

@ApplicationScoped
public class PaintingTranslationService {

    @Inject
    @RestClient
    MyMemoryClient myMemoryClient;

    public PaintingTranslationResponse translate(PaintingTranslationRequest request) {
        if (request.sourceLanguage().equals(request.targetLanguage())) {
            return new PaintingTranslationResponse(request.title(), request.description(), request.medium());
        }
        return new PaintingTranslationResponse(
                translateText(request.title(), request.sourceLanguage(), request.targetLanguage()),
                translateText(request.description(), request.sourceLanguage(), request.targetLanguage()),
                translateText(request.medium(), request.sourceLanguage(), request.targetLanguage())
        );
    }

    private String translateText(String text, String sourceLanguage, String targetLanguage) {
        try {
            MyMemoryClient.MyMemoryResponse response = myMemoryClient.translate(
                    text,
                    sourceLanguage + "|" + targetLanguage
            );
            if (response == null || response.responseStatus != 200
                    || response.responseData == null || response.responseData.translatedText == null
                    || response.responseData.translatedText.isBlank()) {
                throw unavailable();
            }
            return response.responseData.translatedText;
        } catch (ProcessingException | WebApplicationException exception) {
            throw unavailable();
        }
    }

    private DomainException unavailable() {
        return new DomainException(Response.Status.SERVICE_UNAVAILABLE, "error.translation.unavailable");
    }
}
