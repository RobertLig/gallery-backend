package com.robert.gallery.storage;

import io.quarkus.arc.profile.IfBuildProfile;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Arrays;
import java.util.List;

@IfBuildProfile("dev")
@ApplicationScoped
public class DevS3CorsConfiguration {

    @Inject
    PaintingStorage storage;

    @ConfigProperty(name = "quarkus.http.cors.origins")
    String configuredOrigins;

    void configure(@Observes StartupEvent event) {
        List<String> origins = Arrays.stream(configuredOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();
        if (origins.isEmpty()) {
            throw new IllegalStateException("At least one frontend origin must be configured for local S3 uploads");
        }

        storage.configureLocalCors(origins);
    }
}
