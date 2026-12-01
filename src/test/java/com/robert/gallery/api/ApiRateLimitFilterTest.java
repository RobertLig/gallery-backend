package com.robert.gallery.api;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.quarkus.test.junit.QuarkusTestProfile;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

@QuarkusTest
@TestProfile(ApiRateLimitFilterTest.LowLimitProfile.class)
class ApiRateLimitFilterTest {

    @Test
    void throttlesGoogleLoginAndReportsRetryWindow() {
        for (int attempt = 0; attempt < 2; attempt++) {
            given()
                    .contentType("application/json")
                    .body("{}")
                    .when().post("/api/v1/auth/google")
                    .then()
                    .statusCode(400);
        }

        given()
                .contentType("application/json")
                .body("{}")
                .when().post("/api/v1/auth/google")
                .then()
                .statusCode(429)
                .header("Retry-After", org.hamcrest.Matchers.notNullValue())
                .body("code", equalTo("error.rate-limit.exceeded"));
    }

    public static class LowLimitProfile implements QuarkusTestProfile {

        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "app.rate-limit.auth.requests", "2",
                    "app.rate-limit.auth.window-seconds", "600"
            );
        }
    }
}
