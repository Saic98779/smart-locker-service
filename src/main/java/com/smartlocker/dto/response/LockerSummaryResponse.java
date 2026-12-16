package com.smartlocker.dto.response;

import com.smartlocker.domain.enums.TemperatureZone;

/**
 * Summary view of a locker unit, used in the list endpoint.
 */
public record LockerSummaryResponse(
    Long id,
    String name,
    TemperatureZone temperatureZone,
    int totalSlots,
    int availableSlots,
    int occupiedSlots,
    int disabledSlots
) {}
