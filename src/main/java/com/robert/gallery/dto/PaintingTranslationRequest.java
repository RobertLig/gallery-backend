package com.robert.gallery.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PaintingTranslationRequest(
        @NotBlank(message = "{error.request.required}")
        @Pattern(regexp = "en|pl", message = "{error.translation.language.invalid}")
        String sourceLanguage,
        @NotBlank(message = "{error.request.required}")
        @Pattern(regexp = "en|pl", message = "{error.translation.language.invalid}")
        String targetLanguage,
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 10000) String description,
        @NotBlank @Size(max = 120) String medium
) {
}
