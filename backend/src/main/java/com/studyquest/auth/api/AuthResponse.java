package com.studyquest.auth.api;

public record AuthResponse(String accessToken, long expiresInSeconds, String displayName) {
}
