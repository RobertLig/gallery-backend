package com.robert.gallery.api;

import com.robert.gallery.api.error.DomainException;
import com.robert.gallery.auth.GoogleIdentity;
import com.robert.gallery.auth.GoogleTokenVerifier;
import com.robert.gallery.domain.User;
import com.robert.gallery.domain.UserLocale;
import com.robert.gallery.domain.UserRole;
import com.robert.gallery.repository.RefreshSessionRepository;
import com.robert.gallery.repository.UserRepository;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusMock;
import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.jwt.build.Jwt;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
@QuarkusTestResource(TestJwtKeyResource.class)
class AuthResourceTest {

    @jakarta.inject.Inject
    UserRepository users;

    @jakarta.inject.Inject
    RefreshSessionRepository refreshSessions;

    MockGoogleVerifier mockVerifier;

    @BeforeEach
    void setUp() {
        QuarkusTransaction.requiringNew().run(() -> {
            refreshSessions.deleteAll();
            users.deleteAll();
        });
        mockVerifier = new MockGoogleVerifier();
        QuarkusMock.installMockForType(mockVerifier, GoogleTokenVerifier.class);
    }

    @Test
    void googleLoginCreatesNewUserAndReturnsTokens() {
        mockVerifier.identity = new GoogleIdentity(
                "google-subject-1",
                "test@example.com",
                "Test User",
                "https://lh3.googleusercontent.com/test-avatar"
        );

        given()
                .contentType("application/json")
                .body("{\"credential\":\"test-google-token\"}")
                .when().post("/api/v1/auth/google")
                .then()
                .statusCode(200)
                .body("accessToken", notNullValue())
                .body("expiresIn", equalTo(900))
                .body("user.id", notNullValue())
                .body("user.email", equalTo("test@example.com"))
                .body("user.displayName", equalTo("Test User"))
                .body("user.role", equalTo("USER"))
                .cookie("gallery_refresh", notNullValue());

        // Verify user was created in DB
        User user = users.findByGoogleSubject("google-subject-1").orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals("test@example.com", user.email);
        org.junit.jupiter.api.Assertions.assertEquals(UserRole.USER, user.role);
    }

    @Test
    void googleLoginReturns401ForInvalidToken() {
        mockVerifier.throwException = true;

        given()
                .contentType("application/json")
                .body("{\"credential\":\"invalid-token\"}")
                .when().post("/api/v1/auth/google")
                .then()
                .statusCode(401)
                .body("code", equalTo("error.auth.google.invalid"));
    }

    @Test
    void googleLoginRejectsMissingCredential() {
        given()
                .contentType("application/json")
                .body("{}")
                .when().post("/api/v1/auth/google")
                .then()
                .statusCode(400);
    }

    @Test
    void googleLoginUpdatesExistingUser() {
        // Pre-create user
        UUID userId = UUID.randomUUID();
        User existing = new User();
        existing.id = userId;
        existing.googleSubject = "google-subject-1";
        existing.email = "test@example.com";
        existing.displayName = "Old Name";
        existing.role = UserRole.USER;
        existing.locale = UserLocale.EN;
        QuarkusTransaction.requiringNew().run(() -> users.persist(existing));

        mockVerifier.identity = new GoogleIdentity(
                "google-subject-1",
                "test@example.com",
                "Updated Name",
                "https://lh3.googleusercontent.com/new-avatar"
        );

        given()
                .contentType("application/json")
                .body("{\"credential\":\"test-google-token\"}")
                .when().post("/api/v1/auth/google")
                .then()
                .statusCode(200)
                .body("user.id", equalTo(userId.toString()))
                .body("user.displayName", equalTo("Updated Name"));
    }

    @Test
    void refreshTokenReturnsNewTokens() {
        mockVerifier.identity = new GoogleIdentity(
                "google-subject-1",
                "test@example.com",
                "Test User",
                null
        );

        // Login first to get refresh cookie
        String refreshCookie = given()
                .contentType("application/json")
                .body("{\"credential\":\"test-google-token\"}")
                .when().post("/api/v1/auth/google")
                .then()
                .statusCode(200)
                .extract().cookie("gallery_refresh");

        // Refresh with the cookie
        given()
                .cookie("gallery_refresh", refreshCookie)
                .when().post("/api/v1/auth/refresh")
                .then()
                .statusCode(200)
                .body("accessToken", notNullValue())
                .body("expiresIn", equalTo(900))
                .cookie("gallery_refresh", notNullValue());
    }

    @Test
    void refreshTokenRejectsInvalidCookie() {
        given()
                .cookie("gallery_refresh", "invalid-token-value")
                .when().post("/api/v1/auth/refresh")
                .then()
                .statusCode(401)
                .body("code", equalTo("error.auth.refresh.invalid"));
    }

    @Test
    void refreshTokenRejectsMissingCookie() {
        given()
                .when().post("/api/v1/auth/refresh")
                .then()
                .statusCode(401)
                .body("code", equalTo("error.auth.refresh.invalid"));
    }

    @Test
    void refreshTokenCanBeUsedOnlyOnce() {
        mockVerifier.identity = new GoogleIdentity(
                "google-subject-1",
                "test@example.com",
                "Test User",
                null
        );

        // Login to get refresh cookie
        String refreshCookie = given()
                .contentType("application/json")
                .body("{\"credential\":\"test-google-token\"}")
                .when().post("/api/v1/auth/google")
                .then()
                .statusCode(200)
                .extract().cookie("gallery_refresh");

        // First refresh succeeds
        given()
                .cookie("gallery_refresh", refreshCookie)
                .when().post("/api/v1/auth/refresh")
                .then()
                .statusCode(200);

        // Second refresh with the same token fails (consumed)
        given()
                .cookie("gallery_refresh", refreshCookie)
                .when().post("/api/v1/auth/refresh")
                .then()
                .statusCode(401)
                .body("code", equalTo("error.auth.refresh.invalid"));
    }

    @Test
    void logoutClearsRefreshCookie() {
        mockVerifier.identity = new GoogleIdentity(
                "google-subject-1",
                "test@example.com",
                "Test User",
                null
        );

        // Login
        String refreshCookie = given()
                .contentType("application/json")
                .body("{\"credential\":\"test-google-token\"}")
                .when().post("/api/v1/auth/google")
                .then()
                .statusCode(200)
                .extract().cookie("gallery_refresh");

        // Logout
        given()
                .cookie("gallery_refresh", refreshCookie)
                .when().post("/api/v1/auth/logout")
                .then()
                .statusCode(204)
                .cookie("gallery_refresh", equalTo(""));

        // Refresh should fail after logout
        given()
                .cookie("gallery_refresh", refreshCookie)
                .when().post("/api/v1/auth/refresh")
                .then()
                .statusCode(401);
    }

    @Test
    void logoutWithoutCookieSucceeds() {
        given()
                .when().post("/api/v1/auth/logout")
                .then()
                .statusCode(204);
    }

    @Test
    void adminEmailIsPromotedToAdminRole() {
        mockVerifier.identity = new GoogleIdentity(
                "google-subject-admin",
                "contact@example.test",
                "Admin User",
                null
        );

        given()
                .contentType("application/json")
                .body("{\"credential\":\"test-google-token\"}")
                .when().post("/api/v1/auth/google")
                .then()
                .statusCode(200)
                .body("user.role", equalTo("ADMIN"));
    }

    private String token(UUID subject) {
        return Jwt.issuer("gallery-app")
                .subject(subject.toString())
                .groups("USER")
                .expiresAt(Instant.now().plusSeconds(600))
                .sign();
    }

    static class MockGoogleVerifier extends com.robert.gallery.auth.GoogleIdTokenVerifierService {
        GoogleIdentity identity;
        boolean throwException;

        @Override
        public GoogleIdentity verify(String credential) {
            if (throwException) {
                throw new DomainException(Response.Status.UNAUTHORIZED, "error.auth.google.invalid");
            }
            return identity;
        }
    }
}
