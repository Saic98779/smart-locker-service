package com.smartlocker.dto.response;

import com.smartlocker.domain.enums.TemperatureZone;

import java.util.List;

/**
 * Detailed view of a locker unit including all its slots.
 * Returned when registering a new locker or fetching a specific locker by name.
 */
public record LockerDetailResponse(
    Long id,
    String name,
    TemperatureZone temperatureZone,
    int totalSlots,
    int availableSlots,
    int occupiedSlots,
    int disabledSlots,
    List<SlotSummaryResponse> slots
) {}
