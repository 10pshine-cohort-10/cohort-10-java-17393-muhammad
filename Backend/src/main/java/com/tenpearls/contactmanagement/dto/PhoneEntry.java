package com.tenpearls.contactmanagement.dto;

import com.tenpearls.contactmanagement.entity.PhoneLabel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record PhoneEntry(
        @NotBlank(message = "Phone number is required")
        @Pattern(regexp = "^\\+?[0-9]{10,15}$",
                message = "Phone must be 10-15 digits, optionally starting with +")
        String number,

        @NotNull(message = "Phone label is required")
        PhoneLabel label) {

    public PhoneEntry {
        if (number != null) {
            number = number.trim();
        }
    }
}