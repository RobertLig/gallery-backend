package com.robert.gallery.api;

import com.robert.gallery.client.MyMemoryClient;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusMock;
import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.jwt.build.Jwt;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

@QuarkusTest
@QuarkusTestResource(TestJwtKeyResource.class)
class PaintingTranslationResourceTest {

    @BeforeEach
    void mockTranslationClient() {
        MyMemoryClient client = (text, languagePair) -> {
            var response = new MyMemoryClient.MyMemoryResponse();
            response.responseStatus = 200;
            response.responseData = new MyMemoryClient.MyMemoryResponse.ResponseData();
            response.responseData.translatedText = languagePair + ": " + text;
            return response;
        };
        QuarkusMock.installMockForType(client, MyMemoryClient.class, RestClient.LITERAL);
    }

    @Test
    void adminCanTranslatePaintingFields() {
        given()
                .auth().oauth2(adminToken())
                .contentType("application/json")
                .body("""
                        {
                          "sourceLanguage": "en",
                          "targetLanguage": "pl",
                          "title": "Blue hour",
                          "description": "A painting description",
                          "medium": "Oil on canvas"
                        }
                        """)
                .when().post("/api/v1/admin/painting-translations")
                .then()
                .statusCode(200)
                .body("title", equalTo("en|pl: Blue hour"))
                .body("description", equalTo("en|pl: A painting description"))
                .body("medium", equalTo("en|pl: Oil on canvas"));
    }

    @Test
    void translationRequiresAdministratorRole() {
        given()
                .auth().oauth2(Jwt.issuer("gallery-app")
                        .subject(UUID.randomUUID().toString())
                        .groups("USER")
                        .expiresAt(Instant.now().plusSeconds(600))
                        .sign())
                .contentType("application/json")
                .body("""
                        {
                          "sourceLanguage": "en",
                          "targetLanguage": "pl",
                          "title": "Blue hour",
                          "description": "A painting description",
                          "medium": "Oil on canvas"
                        }
                        """)
                .when().post("/api/v1/admin/painting-translations")
                .then()
                .statusCode(403);
    }

    private String adminToken() {
        return Jwt.issuer("gallery-app")
                .subject(UUID.randomUUID().toString())
                .groups("ADMIN")
                .expiresAt(Instant.now().plusSeconds(600))
                .sign();
    }
}
