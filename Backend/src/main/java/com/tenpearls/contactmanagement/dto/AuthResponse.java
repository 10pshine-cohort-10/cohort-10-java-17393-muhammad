package com.tenpearls.contactmanagement.dto;

public record AuthResponse(String accessToken, String tokenType, long expiresInSeconds) {
}