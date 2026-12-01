package com.robert.gallery.auth;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.robert.gallery.api.error.DomainException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.annotation.PostConstruct;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class GoogleIdTokenVerifierService implements GoogleTokenVerifier {

    private static final Logger LOG = Logger.getLogger(GoogleIdTokenVerifierService.class);
    private static final long CLOCK_SKEW_SECONDS = 300;
    private static final List<String> VALID_ISSUERS = List.of("accounts.google.com", "https://accounts.google.com");

    @ConfigProperty(name = "google.client.id")
    Optional<String> configuredClientId;

    private String clientId;
    private GoogleIdTokenVerifier verifier;

    @PostConstruct
    void initialize() {
        clientId = configuredClientId.map(String::trim).orElse("");
        if (!clientId.isBlank() && !clientId.equals("replace-with-google-client-id")) {
            verifier = new GoogleIdTokenVerifier.Builder(
                    new NetHttpTransport(),
                    GsonFactory.getDefaultInstance()
            ).setAudience(List.of(clientId)).build();
            LOG.infof("Google ID token verifier initialized with client ID: %s", clientId);
        } else {
            LOG.warn("Google ID token verifier NOT initialized - Google sign-in will be unavailable");
        }
    }

    @Override
    public GoogleIdentity verify(String credential) {
        if (verifier == null) {
            throw new DomainException(Response.Status.SERVICE_UNAVAILABLE, "error.auth.google.unconfigured");
        }

        GoogleIdToken token;
        try {
            LOG.debugf("Verifying Google ID token, length: %d", credential.length());
            token = verifier.verify(credential);
        } catch (Exception exception) {
            String detail = exception.getClass().getSimpleName()
                    + (exception.getMessage() == null ? "" : ": " + exception.getMessage());
            LOG.errorf(exception, "Google ID token verification failed: %s (token length: %d)",
                    detail, credential.length());
            throw new DomainException(Response.Status.UNAUTHORIZED, "error.auth.google.invalid", detail);
        }

        if (token == null) {
            String detail = describeRejectedToken(credential);
            LOG.warnf("Google ID token was rejected: %s", detail);
            throw new DomainException(Response.Status.UNAUTHORIZED, "error.auth.google.invalid", detail);
        }

        GoogleIdToken.Payload payload = token.getPayload();
        String name = payload.get("name") == null ? null : payload.get("name").toString();
        String picture = payload.get("picture") == null ? null : payload.get("picture").toString();

        List<String> problems = invalidClaims(payload, name, picture);
        if (!problems.isEmpty()) {
            String detail = String.join(", ", problems);
            LOG.warnf("Google ID token payload was rejected: %s", detail);
            throw new DomainException(Response.Status.UNAUTHORIZED, "error.auth.google.invalid", detail);
        }

        return new GoogleIdentity(
                payload.getSubject(),
                payload.getEmail().toLowerCase(java.util.Locale.ROOT),
                name,
                picture
        );
    }

    private List<String> invalidClaims(GoogleIdToken.Payload payload, String name, String picture) {
        List<String> problems = new ArrayList<>();
        if (!Boolean.TRUE.equals(payload.getEmailVerified())) {
            problems.add("email is not verified");
        }
        if (payload.getSubject() == null) {
            problems.add("subject is missing");
        }
        if (payload.getEmail() == null) {
            problems.add("email is missing");
        } else if (payload.getEmail().length() > 320) {
            problems.add("email is too long");
        }
        if (name == null || name.isBlank()) {
            problems.add("name is missing");
        } else if (name.length() > 200) {
            problems.add("name is too long");
        }
        if (!isValidPictureUrl(picture)) {
            problems.add("picture URL is invalid");
        }
        return problems;
    }

    /**
     * Builds a non-sensitive explanation of why the token was rejected. Only IDs, timestamps and
     * booleans are reported; e-mail addresses and other personal data are never logged here.
     */
    private String describeRejectedToken(String credential) {
        try {
            GoogleIdToken parsed = GoogleIdToken.parse(GsonFactory.getDefaultInstance(), credential);
            GoogleIdToken.Payload payload = parsed.getPayload();
            List<String> problems = new ArrayList<>();
            long now = System.currentTimeMillis() / 1000L;

            List<String> audience = payload.getAudienceAsList();
            if (!audience.contains(clientId)) {
                problems.add("audience " + audience + " does not match configured client ID " + clientId);
            }

            Long expiresAt = payload.getExpirationTimeSeconds();
            if (expiresAt == null) {
                problems.add("expiration time is missing");
            } else if (expiresAt + CLOCK_SKEW_SECONDS < now) {
                problems.add("token expired at " + expiresAt + " (server time " + now + ")");
            }

            Long issuedAt = payload.getIssuedAtTimeSeconds();
            if (issuedAt == null) {
                problems.add("issued-at time is missing");
            } else if (issuedAt - CLOCK_SKEW_SECONDS > now) {
                problems.add("token issued in the future at " + issuedAt + " (server time " + now + ")");
            }

            String issuer = payload.getIssuer();
            if (issuer == null || !VALID_ISSUERS.contains(issuer)) {
                problems.add("unexpected issuer " + issuer);
            }

            if (problems.isEmpty()) {
                problems.add("token signature could not be verified");
            }
            return String.join("; ", problems);
        } catch (Exception exception) {
            return "credential is not a well-formed Google ID token";
        }
    }

    private boolean isValidPictureUrl(String picture) {
        if (picture == null) {
            return true;
        }
        try {
            URI uri = URI.create(picture);
            return picture.length() <= 2048 && "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
