package com.robert.gallery.service;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
class ApiRateLimitServiceTest {

    @Inject
    ApiRateLimitService limits;

    @Test
    void enforcesFixedWindowAcrossRequests() throws Exception {
        String client = "rate-limit-test-" + UUID.randomUUID();

        RateLimitResult first = limits.consume("test", client, 2, 60);
        RateLimitResult second = limits.consume("test", client, 2, 60);
        RateLimitResult third = limits.consume("test", client, 2, 60);

        assertTrue(first.allowed());
        org.junit.jupiter.api.Assertions.assertEquals(1, first.remaining());
        assertTrue(second.allowed());
        org.junit.jupiter.api.Assertions.assertEquals(0, second.remaining());
        assertFalse(third.allowed());
        assertTrue(third.retryAfterSeconds() > 0);
    }
}
