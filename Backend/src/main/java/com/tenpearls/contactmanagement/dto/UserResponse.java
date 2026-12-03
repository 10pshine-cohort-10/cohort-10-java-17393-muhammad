package com.tenpearls.contactmanagement.dto;

import java.time.Instant;

public record UserResponse(Long id, String email, String phone, Instant createdAt) {
}