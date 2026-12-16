package com.smartlocker.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Request payload for validating a pickup code at a locker keypad.
 */
public record PickupCodeRequest(

    @NotBlank(message = "Pickup code is required")
    @Pattern(regexp = "\\d{6}", message = "Pickup code must be exactly 6 digits")
    String pickupCode
) {}
