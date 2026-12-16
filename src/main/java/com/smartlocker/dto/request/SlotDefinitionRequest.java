package com.smartlocker.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Defines the position and physical dimensions of a single slot within a locker unit.
 */
public record SlotDefinitionRequest(

    @NotNull(message = "Column is required")
    @Min(value = 1, message = "Column must be at least 1")
    Integer column,

    @NotNull(message = "Row is required")
    @Min(value = 1, message = "Row must be at least 1")
    Integer row,

    @NotNull(message = "Width is required")
    @Min(value = 1, message = "Width must be at least 1 mm")
    Integer widthMm,

    @NotNull(message = "Height is required")
    @Min(value = 1, message = "Height must be at least 1 mm")
    Integer heightMm,

    @NotNull(message = "Depth is required")
    @Min(value = 1, message = "Depth must be at least 1 mm")
    Integer depthMm
) {}
