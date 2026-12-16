package com.tenpearls.contactmanagement.dto;

import java.time.Instant;
import java.util.List;

public record ContactResponse(
        Long id,
        String firstName,
        String lastName,
        String title,
        List<EmailEntry> emails,
        List<PhoneEntry> phones,
        Instant createdAt,
        Instant updatedAt) {
}