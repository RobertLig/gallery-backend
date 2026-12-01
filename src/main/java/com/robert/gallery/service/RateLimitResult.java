package com.robert.gallery.service;

public record RateLimitResult(boolean allowed, int retryAfterSeconds, int remaining) {
}
