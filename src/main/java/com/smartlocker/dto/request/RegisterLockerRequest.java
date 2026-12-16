package com.smartlocker.dto.request;

import com.smartlocker.domain.enums.TemperatureZone;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Request payload for registering a new locker unit with its slot layout.
 */
public record RegisterLockerRequest(

    @NotBlank(message = "Locker name is required")
    String name,

    @NotNull(message = "Temperature zone is required")
    TemperatureZone temperatureZone,

    @NotEmpty(message = "At least one slot definition is required")
    @Valid
    List<SlotDefinitionRequest> slots
) {}
