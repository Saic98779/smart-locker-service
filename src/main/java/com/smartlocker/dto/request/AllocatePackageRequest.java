package com.smartlocker.dto.request;

import com.smartlocker.domain.enums.TemperatureZone;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload for allocating a locker slot to a package.
 * The service will find the best-fit available slot that matches the
 * temperature zone and can physically contain the package dimensions.
 */
public record AllocatePackageRequest(

    @NotBlank(message = "Tracking number is required")
    String trackingNumber,

    @NotBlank(message = "Recipient name is required")
    String recipientName,

    @NotNull(message = "Width is required")
    @Min(value = 1, message = "Width must be at least 1 mm")
    Integer widthMm,

    @NotNull(message = "Height is required")
    @Min(value = 1, message = "Height must be at least 1 mm")
    Integer heightMm,

    @NotNull(message = "Depth is required")
    @Min(value = 1, message = "Depth must be at least 1 mm")
    Integer depthMm,

    @NotNull(message = "Temperature zone is required")
    TemperatureZone temperatureZone
) {}
