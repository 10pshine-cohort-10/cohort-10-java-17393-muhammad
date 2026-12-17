package com.tenpearls.contactmanagement.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ContactRequest(
        @NotBlank(message = "First name is required")
        @Size(max = 100, message = "First name must be at most 100 characters")
        String firstName,

        @NotBlank(message = "Last name is required")
        @Size(max = 100, message = "Last name must be at most 100 characters")
        String lastName,

        @Size(max = 100, message = "Title must be at most 100 characters")
        String title,

        @Size(max = 10, message = "A contact can have at most 10 email addresses")
        List<@NotNull(message = "Email entry must not be null") @Valid EmailEntry> emails,

        @Size(max = 10, message = "A contact can have at most 10 phone numbers")
        List<@NotNull(message = "Phone entry must not be null") @Valid PhoneEntry> phones) {

    public ContactRequest {
        // Normalize before validation runs
        if (firstName != null) {
            firstName = firstName.trim();
        }
        if (lastName != null) {
            lastName = lastName.trim();
        }
        if (title != null) {
            title = title.trim();
            if (title.isEmpty()) {
                title = null;
            }
        }
        emails = emails == null ? List.of() : emails;
        phones = phones == null ? List.of() : phones;
    }
}