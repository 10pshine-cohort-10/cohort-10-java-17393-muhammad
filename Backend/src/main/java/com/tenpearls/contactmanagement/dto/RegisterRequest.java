package com.tenpearls.contactmanagement.dto;

import java.util.Locale;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @Email(message = "Email format is invalid")
        @Size(max = 255, message = "Email must be at most 255 characters")
        String email,

        @Pattern(regexp = "^(\\+?[0-9]{10,15})?$",
                message = "Phone must be 10-15 digits, optionally starting with +")
        String phone,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
        String password) {

    public RegisterRequest {
        // Normalize before validation runs, so " Alice@Example.com " is trimmed and lowercased first
        if (email != null) {
            email = email.trim().toLowerCase(Locale.ROOT);
        }
        if (phone != null) {
            phone = phone.trim();
        }
    }
}